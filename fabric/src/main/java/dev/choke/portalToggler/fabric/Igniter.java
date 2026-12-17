package dev.choke.portalToggler.fabric;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Remembers which player is lighting a fire, so a nether portal that forms from it can be
 * attributed to them (for bypass permissions and the message). Fire placed any other way has
 * no igniter.
 */
public final class Igniter {
    private static final ThreadLocal<ServerPlayer> CURRENT = new ThreadLocal<>();

    private Igniter() {
    }

    public static <T> T with(@Nullable Player player, Supplier<T> action) {
        ServerPlayer previous = CURRENT.get();
        CURRENT.set(player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
        try {
            return action.get();
        } finally {
            CURRENT.set(previous);
        }
    }

    public static @Nullable ServerPlayer current() {
        return CURRENT.get();
    }
}
