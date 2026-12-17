package dev.choke.portalToggler.common;

import dev.choke.portalToggler.common.config.Messages;
import dev.choke.portalToggler.common.config.PortalConfig;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Decides whether a portal action may happen, and tells the player when it may not. The
 * platform calls these from its events or hooks and cancels the action when they return
 * {@code false}. Main thread only.
 */
public final class PortalGuard {
    private final LockRegistry locks;
    private final PortalConfig config;
    private final Messages messages;
    private final PlatformLogger logger;

    public PortalGuard(LockRegistry locks, PortalConfig config, Messages messages, PlatformLogger logger) {
        this.locks = locks;
        this.config = config;
        this.messages = messages;
        this.logger = logger;
    }

    /** A player about to travel through a portal of this type, in either direction. */
    public boolean allowPlayerEntry(PortalType portal, Sender player) {
        if (locks.isEnabled(portal, PortalAction.ENTRY)
                || player.hasPermission("portaltoggler.bypass.enter." + portal.id())) {
            return true;
        }
        send(player, "disabled-portal-attempt", portal);
        return false;
    }

    /** A non-player entity about to travel through a portal into this portal's dimension. */
    public boolean allowEntityEntry(PortalType destination) {
        return locks.isEnabled(destination, PortalAction.ENTRY);
    }

    /**
     * Fire placed inside a nether portal frame.
     *
     * @param player the player who lit it, or {@code null} if it was not lit by a player
     *               (fire spread, lava, dispensers, other entities)
     */
    public boolean allowNetherPortalCreation(@Nullable Sender player) {
        if (locks.isEnabled(PortalType.NETHER, PortalAction.CREATION)) {
            debugLog("Nether portal creation is enabled, allowing creation");
            return true;
        }

        if (player == null) {
            debugLog("Non-player entity attempted to create nether portal, cancelling event");
            return false;
        }

        debugLog("Player " + player.name() + " attempted to create a nether portal");
        if (player.hasPermission("portaltoggler.bypass.create.nether")) {
            debugLog("Player " + player.name() + " has bypass permission, allowing portal creation");
            return true;
        }

        debugLog("Cancelled nether portal creation for player " + player.name() + " (no bypass permission)");
        send(player, "disabled-nether-portal-creation", PortalType.NETHER);
        return false;
    }

    /** A player using an eye of ender on an end portal frame. */
    public boolean allowEndPortalCreation(Sender player) {
        if (locks.isEnabled(PortalType.END, PortalAction.CREATION)
                || player.hasPermission("portaltoggler.bypass.create.end")) {
            return true;
        }
        send(player, "disabled-end-portal-creation", PortalType.END);
        return false;
    }

    private void send(Sender player, String key, PortalType portal) {
        Component message = messages.getMessage(key, player.uuid(), true, false, "portal", portal.displayName());
        if (message != null) {
            player.sendMessage(message);
        }
    }

    private void debugLog(String message) {
        if (config.isDebugEnabled()) {
            logger.info(message);
        }
    }
}
