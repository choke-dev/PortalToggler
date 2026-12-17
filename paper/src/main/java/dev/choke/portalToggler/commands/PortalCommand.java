package dev.choke.portalToggler.commands;

import dev.choke.portalToggler.common.command.PortalCommandHandler;
import dev.choke.portalToggler.platform.BukkitSender;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Passes {@code /portal} to the shared command handler. */
public class PortalCommand implements CommandExecutor, TabCompleter {
    private final PortalCommandHandler handler;

    public PortalCommand(PortalCommandHandler handler) {
        this.handler = handler;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        handler.execute(new BukkitSender(sender), args);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        return handler.complete(new BukkitSender(sender), args);
    }
}
