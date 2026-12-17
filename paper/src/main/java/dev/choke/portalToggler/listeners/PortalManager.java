package dev.choke.portalToggler.listeners;

import dev.choke.portalToggler.common.PortalGuard;
import dev.choke.portalToggler.common.PortalType;
import dev.choke.portalToggler.platform.BukkitSender;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;

/** Feeds Bukkit's portal events to the shared {@link PortalGuard}. */
public class PortalManager implements Listener {
    private final PortalGuard guard;

    public PortalManager(PortalGuard guard) {
        this.guard = guard;
    }

    @EventHandler
    public void onPortalTeleport(PlayerPortalEvent event) {
        PortalType portal;
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {
            portal = PortalType.NETHER;
        } else if (event.getCause() == PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            portal = PortalType.END;
        } else {
            return;
        }

        if (!guard.allowPlayerEntry(portal, new BukkitSender(event.getPlayer()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPortalCreation(PortalCreateEvent event) {
        if (event.getReason() != PortalCreateEvent.CreateReason.FIRE) {
            return;
        }

        BukkitSender player = event.getEntity() instanceof Player p ? new BukkitSender(p) : null;
        if (!guard.allowNetherPortalCreation(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEyeInsertion(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();

        // Check if player is trying to insert an eye of ender into an end portal frame
        if (event.getAction().isRightClick() &&
                event.getItem() != null &&
                event.getItem().getType() == Material.ENDER_EYE &&
                block != null &&
                block.getType() == Material.END_PORTAL_FRAME &&
                !guard.allowEndPortalCreation(new BukkitSender(event.getPlayer()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityPortal(EntityPortalEvent event) {
        // getTo() is @Nullable (e.g. no destination could be found)
        Location to = event.getTo();
        if (to == null || to.getWorld() == null) {
            return;
        }

        World.Environment destination = to.getWorld().getEnvironment();
        PortalType portal;
        if (destination == World.Environment.NETHER) {
            portal = PortalType.NETHER;
        } else if (destination == World.Environment.THE_END) {
            portal = PortalType.END;
        } else {
            return;
        }

        if (!guard.allowEntityEntry(portal)) {
            event.setCancelled(true);
        }
    }
}
