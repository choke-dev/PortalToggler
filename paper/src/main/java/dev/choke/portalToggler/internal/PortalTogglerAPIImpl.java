package dev.choke.portalToggler.internal;

import dev.choke.portalToggler.api.PortalTogglerAPI;
import dev.choke.portalToggler.common.LockRegistry;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

import static dev.choke.portalToggler.internal.ApiTypes.toCommon;

/**
 * Internal implementation of {@link PortalTogglerAPI}, on top of the shared {@link LockRegistry}.
 * Not part of the public API.
 */
public final class PortalTogglerAPIImpl implements PortalTogglerAPI, Listener {
    private static final int API_VERSION = 1;

    private final LockRegistry locks;

    public PortalTogglerAPIImpl(LockRegistry locks) {
        this.locks = locks;
    }

    @Override
    public int apiVersion() {
        return API_VERSION;
    }

    @Override
    public boolean isEnabled(@NotNull PortalType portal, @NotNull Action action) {
        Objects.requireNonNull(portal, "portal");
        Objects.requireNonNull(action, "action");
        return locks.isEnabled(toCommon(portal), toCommon(action));
    }

    @Override
    public void disable(@NotNull Plugin owner, @NotNull PortalType portal,
                        @NotNull Action action, @Nullable String reason) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(portal, "portal");
        Objects.requireNonNull(action, "action");
        if (!owner.isEnabled()) {
            throw new IllegalStateException("Plugin " + owner.getName() + " is not enabled");
        }

        // The owner may be disabled between the check above and storing the lock; if so, its
        // PluginDisableEvent may already have run, so the registry drops the lock rather than leak it.
        if (!locks.lock(owner.getName(), toCommon(portal), toCommon(action), reason, owner::isEnabled)) {
            throw new IllegalStateException("Plugin " + owner.getName() + " is not enabled");
        }
    }

    @Override
    public boolean release(@NotNull Plugin owner, @NotNull PortalType portal,
                           @NotNull Action action) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(portal, "portal");
        Objects.requireNonNull(action, "action");
        return locks.release(owner.getName(), toCommon(portal), toCommon(action));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginDisable(PluginDisableEvent event) {
        locks.releaseAll(event.getPlugin().getName());
    }
}
