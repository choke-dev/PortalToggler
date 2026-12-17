package dev.choke.portalToggler.fabric.platform;

import dev.choke.portalToggler.common.Sender;
import net.kyori.adventure.text.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** A player, outside of a command (e.g. walking into a portal). */
public record PlayerSender(ServerPlayer player) implements Sender {
    @Override
    public String name() {
        return player.getName().getString();
    }

    @Override
    public UUID uuid() {
        return player.getUUID();
    }

    @Override
    public boolean hasPermission(String node) {
        return player.checkPermission(FabricPermissions.id(node), FabricPermissions.FALLBACK_LEVEL);
    }

    @Override
    public void sendMessage(Component message) {
        player.sendSystemMessage(TextBridge.toNative(message, player.level().registryAccess()));
    }
}
