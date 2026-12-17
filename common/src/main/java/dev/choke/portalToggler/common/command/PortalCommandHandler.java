package dev.choke.portalToggler.common.command;

import dev.choke.portalToggler.common.LockRegistry;
import dev.choke.portalToggler.common.PortalAction;
import dev.choke.portalToggler.common.PortalType;
import dev.choke.portalToggler.common.Sender;
import dev.choke.portalToggler.common.config.Messages;
import dev.choke.portalToggler.common.config.PortalConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@code /portal} and its subcommands. The platform registers the command and passes the
 * arguments after the command name, split on spaces. Main thread only.
 */
public final class PortalCommandHandler {
    private static final String ADMIN_PERMISSION = "portaltoggler.admin";
    private static final String UNLOCK_PERMISSION = "portaltoggler.admin.unlock";

    private final PortalConfig config;
    private final Messages messages;
    private final LockRegistry locks;
    private final boolean unlockAvailable;

    /**
     * @param unlockAvailable whether {@code /portal unlock} exists: only where other plugins or
     *                        mods can place locks through a public API
     */
    public PortalCommandHandler(PortalConfig config, Messages messages, LockRegistry locks, boolean unlockAvailable) {
        this.config = config;
        this.messages = messages;
        this.locks = locks;
        this.unlockAvailable = unlockAvailable;
    }

    public void execute(Sender sender, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (unlockAvailable && sub.equals("unlock")) {
            if (!sender.hasPermission(UNLOCK_PERMISSION)) {
                sendMessage(sender, "no-permission");
                return;
            }
            if (args.length < 3) {
                sendMessage(sender, "unlock-usage");
                return;
            }
            handleUnlock(sender, args[1], args[2], args.length > 3 ? args[3] : null);
            return;
        }

        switch (sub) {
            case "reload", "toggle", "status", "enable", "disable" -> {
                if (!sender.hasPermission(ADMIN_PERMISSION)) {
                    sendMessage(sender, "no-permission");
                    return;
                }
            }
            default -> {
                sendHelp(sender);
                return;
            }
        }

        switch (sub) {
            case "reload" -> {
                config.reload();
                messages.reload();
                sendMessage(sender, "reload-success");
            }
            case "status" -> handleStatus(sender, args.length > 1 ? args[1] : null);
            default -> { // toggle, enable, disable
                if (args.length < 3) {
                    sendMessage(sender, "command-usage");
                    return;
                }
                Boolean target = sub.equals("toggle") ? null : sub.equals("enable");
                handleSet(sender, args[1], args[2], target);
            }
        }
    }

    public List<String> complete(Sender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 0) {
            return completions;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        boolean canUnlock = unlockAvailable && sender.hasPermission(UNLOCK_PERMISSION);

        if (args.length == 1) {
            completions.addAll(Arrays.asList("reload", "toggle", "status", "enable", "disable"));
            if (canUnlock) {
                completions.add("unlock");
            }
        } else if (args.length == 2 && (List.of("toggle", "enable", "disable", "status").contains(sub)
                || unlockAvailable && sub.equals("unlock"))) {
            completions.addAll(Arrays.asList("nether", "end"));
        } else if (args.length == 3 && (List.of("toggle", "enable", "disable").contains(sub)
                || unlockAvailable && sub.equals("unlock"))) {
            completions.addAll(Arrays.asList("entry", "creation"));
        } else if (args.length == 4 && canUnlock && sub.equals("unlock")) {
            PortalType portal = PortalType.parse(args[1]);
            PortalAction action = PortalAction.parse(args[2]);
            completions.addAll(portal != null && action != null
                    ? locks.getLocks(portal, action).keySet()
                    : locks.getAllLockHolders());
        } else {
            return completions;
        }

        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return completions.stream()
                .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(typed))
                .collect(Collectors.toList());
    }

    private void handleStatus(Sender sender, String portalArg) {
        if (portalArg == null) {
            sendMessage(sender, "portal-status");
            for (PortalType portal : PortalType.values()) {
                showPortalStatus(sender, portal);
            }
            return;
        }

        PortalType portal = PortalType.parse(portalArg);
        if (portal == null) {
            sendMessage(sender, "invalid-portal-type");
            return;
        }
        showPortalStatus(sender, portal);
    }

    private void showPortalStatus(Sender sender, PortalType portal) {
        sendMessage(sender, "portal-status-header", "portal", portal.displayName());
        for (PortalAction action : PortalAction.values()) {
            boolean configEnabled = config.isPortalEnabled(portal, action);
            Map<String, String> held = locks.getLocks(portal, action);
            boolean effective = configEnabled && held.isEmpty();
            sendLine(sender, "portal-status-line",
                    "mode", modeName(sender, action),
                    "effective-status", statusText(effective),
                    "config-status", statusText(configEnabled));
            held.forEach((owner, reason) -> sendLine(sender, "portal-status-lock",
                    "plugin", escape(owner),
                    "reason", escape(reason)));
        }
    }

    /** @param target {@code true}/{@code false} to enable/disable, {@code null} to toggle */
    private void handleSet(Sender sender, String portalArg, String modeArg, Boolean target) {
        PortalAction action = PortalAction.parse(modeArg);
        if (action == null) {
            sendMessage(sender, "invalid-mode");
            return;
        }
        PortalType portal = PortalType.parse(portalArg);
        if (portal == null) {
            sendMessage(sender, "invalid-portal-type");
            return;
        }

        boolean newState = target != null ? target : !config.isPortalEnabled(portal, action);
        config.setPortalEnabled(portal, action, newState);

        String portalName = portal.displayName();
        String modeName = modeName(sender, action);
        if (!newState) {
            sendMessage(sender, "portal-disabled", "portal", portalName, "mode", modeName);
            return;
        }

        Map<String, String> held = locks.getLocks(portal, action);
        if (held.isEmpty()) {
            sendMessage(sender, "portal-enabled", "portal", portalName, "mode", modeName);
        } else {
            sendMessage(sender, "portal-enabled-but-locked",
                    "portal", portalName,
                    "mode", modeName,
                    "plugins", joinEscaped(held.keySet()));
        }
    }

    private void handleUnlock(Sender sender, String portalArg, String modeArg, String ownerArg) {
        PortalAction action = PortalAction.parse(modeArg);
        if (action == null) {
            sendMessage(sender, "invalid-mode");
            return;
        }
        PortalType portal = PortalType.parse(portalArg);
        if (portal == null) {
            sendMessage(sender, "invalid-portal-type");
            return;
        }

        Map<String, String> removed = locks.adminUnlock(sender, portal, action, ownerArg);
        String portalName = portal.displayName();
        String modeName = modeName(sender, action);
        if (removed.isEmpty()) {
            sendMessage(sender, "unlock-none", "portal", portalName, "mode", modeName);
            return;
        }
        sendMessage(sender, "unlock-success",
                "portal", portalName,
                "mode", modeName,
                "count", String.valueOf(removed.size()),
                "plugins", joinEscaped(removed.keySet()));
    }

    private void sendHelp(Sender sender) {
        sendMessage(sender, "help-header");
        sendMessage(sender, "help-reload");
        sendMessage(sender, "help-toggle");
        sendMessage(sender, "help-status");
        sendMessage(sender, "help-enable");
        sendMessage(sender, "help-disable");
        if (unlockAvailable && sender.hasPermission(UNLOCK_PERMISSION)) {
            sendMessage(sender, "help-unlock");
        }
    }

    private String modeName(Sender sender, PortalAction action) {
        Component modeComponent = messages.getMessage("mode-" + action.id(), sender.uuid(), false, true);
        return modeComponent != null ? PlainTextComponentSerializer.plainText().serialize(modeComponent) : action.id();
    }

    private String statusText(boolean enabled) {
        return messages.getRaw(enabled ? "status-enabled" : "status-disabled");
    }

    /** Owner names and lock reasons come from other plugins; never let them inject MiniMessage tags. */
    private static String escape(String text) {
        return MiniMessage.miniMessage().escapeTags(text);
    }

    private static String joinEscaped(Collection<String> names) {
        return names.stream().map(PortalCommandHandler::escape).collect(Collectors.joining(", "));
    }

    private void sendMessage(Sender sender, String key, String... replacements) {
        send(sender, key, true, replacements);
    }

    /** Continuation line of a multi-line output: no prefix. */
    private void sendLine(Sender sender, String key, String... replacements) {
        send(sender, key, false, replacements);
    }

    private void send(Sender sender, String key, boolean prefix, String... replacements) {
        Component message = messages.getMessage(key, sender.uuid(), prefix, true, replacements);
        if (message != null) {
            sender.sendMessage(message);
        }
    }
}
