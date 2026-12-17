package dev.choke.portalToggler.platform;

import dev.choke.portalToggler.common.Sender;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Adapts a Bukkit command sender (player or console) for the shared code. */
public record BukkitSender(CommandSender handle) implements Sender {
    @Override
    public String name() {
        return handle.getName();
    }

    @Override
    public @Nullable UUID uuid() {
        return handle instanceof Player player ? player.getUniqueId() : null;
    }

    @Override
    public boolean hasPermission(String node) {
        return handle.hasPermission(node);
    }

    @Override
    public void sendMessage(Component message) {
        handle.sendMessage(message);
    }
}
