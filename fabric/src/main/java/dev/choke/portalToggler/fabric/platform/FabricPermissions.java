package dev.choke.portalToggler.fabric.platform;

import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionLevel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Translates the shared code's dotted permission nodes to Fabric permission ids:
 * {@code portaltoggler.bypass.enter.nether} becomes {@code portaltoggler:bypass.enter.nether}.
 */
public final class FabricPermissions {
    /** Without a permissions mod, only operators at the highest level (4, the default op level) pass. */
    public static final PermissionLevel FALLBACK_LEVEL = PermissionLevel.OWNERS;

    private static final Map<String, Identifier> IDS = new ConcurrentHashMap<>();

    private FabricPermissions() {
    }

    public static Identifier id(String node) {
        return IDS.computeIfAbsent(node, n -> {
            int dot = n.indexOf('.');
            return dot < 0
                    ? Identifier.fromNamespaceAndPath("portaltoggler", n)
                    : Identifier.fromNamespaceAndPath(n.substring(0, dot), n.substring(dot + 1));
        });
    }
}
