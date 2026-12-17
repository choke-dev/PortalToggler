package dev.choke.portalToggler.common;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** A player or the console, as seen by the shared code. */
public interface Sender {
    String name();

    /** @return the player's UUID, or {@code null} if this sender is not a player */
    @Nullable UUID uuid();

    /**
     * @param node a permission node such as {@code portaltoggler.admin}. Platforms that do not
     *             use dotted nodes translate it.
     */
    boolean hasPermission(String node);

    void sendMessage(Component message);
}
