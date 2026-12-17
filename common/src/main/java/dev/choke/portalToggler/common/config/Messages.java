package dev.choke.portalToggler.common.config;

import dev.choke.portalToggler.common.PlatformLogger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** messages.yml: MiniMessage templates, with a per-player cooldown for repeated warnings. */
public final class Messages {
    private static final long DEFAULT_COOLDOWN = 10000; // 10 seconds in milliseconds
    private static final String DEFAULT_PREFIX = "<dark_gray>[<aqua>PortalToggler<dark_gray>]";

    private final Supplier<ConfigFile> loader;
    private final PlatformLogger logger;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<String, Map<UUID, Long>> messageCooldowns = new HashMap<>();
    private ConfigFile messages;
    private String prefix;

    /**
     * @param loader reads messages.yml from disk (creating it if missing), with the bundled
     *               file as defaults for keys the user's file lacks
     */
    public Messages(Supplier<ConfigFile> loader, PlatformLogger logger) {
        this.loader = loader;
        this.logger = logger;
        load();
    }

    private void load() {
        messages = loader.get();
        String configuredPrefix = messages.getString("prefix");
        prefix = configuredPrefix != null ? configuredPrefix : DEFAULT_PREFIX;
    }

    /** Main thread only: re-reads messages.yml and resets cooldowns. */
    public void reload() {
        load();
        messageCooldowns.clear();
    }

    /** @return the raw MiniMessage string for {@code key}, or {@code null} if missing */
    public @Nullable String getRaw(String key) {
        return messages.getString(key);
    }

    /**
     * @param player         the recipient, for the cooldown; {@code null} for the console
     * @param bypassCooldown {@code true} to always return the message and not start a cooldown
     * @param replacements   alternating placeholder names and values, e.g. {@code "portal", "Nether"}
     * @return the message, or {@code null} if it is on cooldown for this player
     */
    public @Nullable Component getMessage(String key, @Nullable UUID player, boolean includePrefix,
                                          boolean bypassCooldown, String... replacements) {
        if (player != null && !bypassCooldown && isOnCooldown(player, key)) {
            return null;
        }

        String message = messages.getString(key);
        if (message == null) {
            logger.warn("Message key '" + key + "' not found in messages.yml");
            return miniMessage.deserialize("<red>Message not found: " + key);
        }

        if (replacements != null) {
            for (int i = 0; i + 1 < replacements.length; i += 2) {
                message = message.replace("{" + replacements[i] + "}", replacements[i + 1]);
            }
        }

        Component component = miniMessage.deserialize(
                includePrefix && !prefix.isEmpty() ? prefix + " " + message : message);

        if (player != null && !bypassCooldown) {
            setCooldown(player, key);
        }
        return component;
    }

    private boolean isOnCooldown(UUID player, String messageKey) {
        Map<UUID, Long> playerCooldowns = messageCooldowns.get(messageKey);
        if (playerCooldowns == null) return false;

        Long cooldownEnd = playerCooldowns.get(player);
        if (cooldownEnd == null) return false;

        if (cooldownEnd <= System.currentTimeMillis()) {
            playerCooldowns.remove(player);
            if (playerCooldowns.isEmpty()) {
                messageCooldowns.remove(messageKey);
            }
            return false;
        }
        return true;
    }

    private void setCooldown(UUID player, String messageKey) {
        messageCooldowns.computeIfAbsent(messageKey, k -> new HashMap<>())
                .put(player, System.currentTimeMillis() + DEFAULT_COOLDOWN);
    }
}
