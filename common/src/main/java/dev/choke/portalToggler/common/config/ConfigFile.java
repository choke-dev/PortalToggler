package dev.choke.portalToggler.common.config;

import org.jetbrains.annotations.Nullable;

/**
 * One YAML file, as loaded by the platform. Paths are dot-separated, e.g.
 * {@code portals.nether.entry.enabled}. Implementations are used from one thread at a time.
 */
public interface ConfigFile {
    boolean getBoolean(String path, boolean defaultValue);

    /** @return the value at {@code path} (falling back to the bundled defaults, if any), or {@code null} */
    @Nullable String getString(String path);

    void set(String path, Object value);

    /** Writes the file to disk, logging any failure. */
    void save();
}
