package dev.choke.portalToggler.fabric.platform;

import dev.choke.portalToggler.common.Sender;
import net.kyori.adventure.text.Component;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Whoever ran a command: a player, the console, a command block, ... */
public record CommandSender(CommandSourceStack source) implements Sender {
    @Override
    public String name() {
        return source.getTextName();
    }

    @Override
    public @Nullable UUID uuid() {
        ServerPlayer player = source.getPlayer();
        return player != null ? player.getUUID() : null;
    }

    @Override
    public boolean hasPermission(String node) {
        return source.checkPermission(FabricPermissions.id(node), FabricPermissions.FALLBACK_LEVEL);
    }

    @Override
    public void sendMessage(Component message) {
        source.sendSystemMessage(TextBridge.toNative(message, source.getLevel().registryAccess()));
    }
}
