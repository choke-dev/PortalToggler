package dev.choke.portalToggler.common.config;

import dev.choke.portalToggler.common.PortalAction;
import dev.choke.portalToggler.common.PortalType;

import java.util.function.Supplier;

/** config.yml: the portal toggles and the debug flag. */
public final class PortalConfig {
    private final Supplier<ConfigFile> loader;
    private ConfigFile config;

    // Snapshot of the settings. ConfigFile implementations are not thread-safe, so anything
    // that may run off the main thread (e.g. the public API) reads these instead of the file.
    private volatile boolean debug;
    private volatile boolean netherEntry = true;
    private volatile boolean netherCreation = true;
    private volatile boolean endEntry = true;
    private volatile boolean endCreation = true;

    /** @param loader reads config.yml from disk, creating it from the defaults if missing */
    public PortalConfig(Supplier<ConfigFile> loader) {
        this.loader = loader;
        reload();
    }

    /** Main thread only: re-reads config.yml from disk. */
    public void reload() {
        config = loader.get();
        refreshCache();
    }

    /** Main thread only. */
    public void save() {
        config.save();
    }

    public boolean isDebugEnabled() {
        return debug;
    }

    /** Thread-safe: reads the cached value, never the file. */
    public boolean isPortalEnabled(PortalType portal, PortalAction action) {
        return switch (portal) {
            case NETHER -> action == PortalAction.ENTRY ? netherEntry : netherCreation;
            case END -> action == PortalAction.ENTRY ? endEntry : endCreation;
        };
    }

    /** Main thread only: updates the config, the cache and the file on disk. */
    public void setPortalEnabled(PortalType portal, PortalAction action, boolean enabled) {
        config.set(path(portal, action), enabled);
        refreshCache();
        save();
    }

    private void refreshCache() {
        debug = config.getBoolean("debug", false);
        netherEntry = read(PortalType.NETHER, PortalAction.ENTRY);
        netherCreation = read(PortalType.NETHER, PortalAction.CREATION);
        endEntry = read(PortalType.END, PortalAction.ENTRY);
        endCreation = read(PortalType.END, PortalAction.CREATION);
    }

    private boolean read(PortalType portal, PortalAction action) {
        return config.getBoolean(path(portal, action), true);
    }

    private static String path(PortalType portal, PortalAction action) {
        return "portals." + portal.id() + "." + action.id() + ".enabled";
    }
}
