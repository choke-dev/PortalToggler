package dev.choke.portalToggler.fabric;

import dev.choke.portalToggler.common.PortalType;
import dev.choke.portalToggler.fabric.platform.PlayerSender;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.Portal;

/** The checks the mixins run. Server thread only. */
public final class PortalHooks {
    private PortalHooks() {
    }

    /**
     * An entity standing in a portal block, about to start (or continue) travelling.
     *
     * <p>Matches the Paper version: players are stopped by portal type in either direction;
     * other entities only when the portal leads into the Nether or the End.
     */
    public static boolean allowPortal(Entity entity, Portal portal) {
        if (!(entity.level() instanceof ServerLevel level) || entity.isOnPortalCooldown()) {
            return true; // vanilla does nothing here either
        }

        PortalType type;
        if (portal instanceof NetherPortalBlock) {
            type = PortalType.NETHER;
        } else if (portal instanceof EndPortalBlock) {
            type = PortalType.END;
        } else {
            return true; // end gateways and modded portals are not ours to control
        }

        if (entity instanceof ServerPlayer player) {
            return PortalTogglerFabric.guard().allowPlayerEntry(type, new PlayerSender(player));
        }

        boolean leavingTargetDimension = type == PortalType.NETHER
                ? level.dimension() == Level.NETHER
                : level.dimension() == Level.END;
        return leavingTargetDimension || PortalTogglerFabric.guard().allowEntityEntry(type);
    }

    /** Fire has just been placed inside an empty, valid nether portal frame. */
    public static boolean allowNetherPortalCreation() {
        ServerPlayer igniter = Igniter.current();
        return PortalTogglerFabric.guard().allowNetherPortalCreation(igniter != null ? new PlayerSender(igniter) : null);
    }
}
