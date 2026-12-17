package dev.choke.portalToggler.common;

import dev.choke.portalToggler.common.config.PortalConfig;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * Portal locks placed by other plugins or mods, keyed by owner name. In memory only.
 * All methods are thread-safe except {@link #adminUnlock}, which notifies the platform.
 */
public final class LockRegistry {
    private static final String NO_REASON = "no reason given";

    /** Told about each lock an administrator removes, so the platform can notify the owner. */
    @FunctionalInterface
    public interface AdminReleaseListener {
        void onAdminRelease(String owner, PortalType portal, PortalAction action, String lockReason, Sender releasedBy);
    }

    private final PortalConfig config;
    private final PlatformLogger logger;
    private final AdminReleaseListener releaseListener;
    /** portal -> action -> (owner name -> reason). Every combination is pre-populated. */
    private final Map<PortalType, Map<PortalAction, ConcurrentHashMap<String, String>>> locks = new EnumMap<>(PortalType.class);

    public LockRegistry(PortalConfig config, PlatformLogger logger, AdminReleaseListener releaseListener) {
        this.config = config;
        this.logger = logger;
        this.releaseListener = releaseListener;
        for (PortalType portal : PortalType.values()) {
            Map<PortalAction, ConcurrentHashMap<String, String>> byAction = new EnumMap<>(PortalAction.class);
            for (PortalAction action : PortalAction.values()) {
                byAction.put(action, new ConcurrentHashMap<>());
            }
            locks.put(portal, byAction);
        }
    }

    /** @return {@code true} if the config enables this portal action and nobody holds a lock on it */
    public boolean isEnabled(PortalType portal, PortalAction action) {
        Objects.requireNonNull(portal, "portal");
        Objects.requireNonNull(action, "action");
        return config.isPortalEnabled(portal, action) && locksFor(portal, action).isEmpty();
    }

    /**
     * Places or replaces {@code owner}'s lock.
     *
     * @param ownerStillActive checked after the lock is stored: if the owner was shut down
     *                         meanwhile, its shutdown cleanup may already have run, so the lock
     *                         is dropped rather than leaked
     * @return {@code false} if the owner was no longer active and nothing was locked
     */
    public boolean lock(String owner, PortalType portal, PortalAction action, @Nullable String reason,
                        BooleanSupplier ownerStillActive) {
        String storedReason = reason == null || reason.isBlank() ? NO_REASON : reason;
        ConcurrentHashMap<String, String> owners = locksFor(portal, action);
        owners.put(owner, storedReason);

        if (!ownerStillActive.getAsBoolean()) {
            owners.remove(owner);
            return false;
        }

        logger.info(owner + " disabled " + describe(portal, action) + ": " + storedReason);
        return true;
    }

    /** @return {@code true} if {@code owner} held a lock and it has been released */
    public boolean release(String owner, PortalType portal, PortalAction action) {
        boolean released = locksFor(portal, action).remove(owner) != null;
        if (released) {
            logger.info(owner + " released its lock on " + describe(portal, action));
        }
        return released;
    }

    /** @return a sorted snapshot of owner name -> reason for one portal action */
    public Map<String, String> getLocks(PortalType portal, PortalAction action) {
        Map<String, String> snapshot = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        snapshot.putAll(locksFor(portal, action));
        return Collections.unmodifiableMap(snapshot);
    }

    /** @return the names of everyone currently holding at least one lock */
    public Set<String> getAllLockHolders() {
        Set<String> holders = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        locks.values().forEach(byAction -> byAction.values().forEach(owners -> holders.addAll(owners.keySet())));
        return holders;
    }

    /**
     * Removes locks on behalf of an administrator. Main thread only (notifies the platform).
     *
     * @param ownerName only remove this owner's lock (case-insensitive), or {@code null} for all
     * @return owner name -> reason of every lock that was removed
     */
    public Map<String, String> adminUnlock(Sender sender, PortalType portal, PortalAction action, @Nullable String ownerName) {
        ConcurrentHashMap<String, String> owners = locksFor(portal, action);
        Map<String, String> removed = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Map.Entry<String, String> entry : owners.entrySet()) {
            String owner = entry.getKey();
            String reason = entry.getValue();
            if (ownerName != null && !owner.equalsIgnoreCase(ownerName)) {
                continue;
            }
            // Conditional remove: if the owner re-locked concurrently, leave the new lock alone.
            if (owners.remove(owner, reason)) {
                removed.put(owner, reason);
            }
        }

        for (Map.Entry<String, String> entry : removed.entrySet()) {
            logger.info(sender.name() + " unlocked " + describe(portal, action)
                    + ": removed lock held by " + entry.getKey() + " (reason: " + entry.getValue() + ")");
            releaseListener.onAdminRelease(entry.getKey(), portal, action, entry.getValue(), sender);
        }
        return removed;
    }

    /** Releases every lock held by {@code owner}, e.g. because it was shut down. */
    public void releaseAll(String owner) {
        for (Map.Entry<PortalType, Map<PortalAction, ConcurrentHashMap<String, String>>> byPortal : locks.entrySet()) {
            for (Map.Entry<PortalAction, ConcurrentHashMap<String, String>> byAction : byPortal.getValue().entrySet()) {
                if (byAction.getValue().remove(owner) != null) {
                    logger.info("Released " + owner + "'s lock on " + describe(byPortal.getKey(), byAction.getKey())
                            + " (plugin disabled)");
                }
            }
        }
    }

    /** Clears all locks. */
    public void clear() {
        locks.values().forEach(byAction -> byAction.values().forEach(Map::clear));
    }

    private ConcurrentHashMap<String, String> locksFor(PortalType portal, PortalAction action) {
        return locks.get(portal).get(action);
    }

    private static String describe(PortalType portal, PortalAction action) {
        return portal.id() + " portal " + action.id();
    }
}
