package dev.choke.portalToggler.config;

import dev.choke.portalToggler.common.config.ConfigFile;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/** A YAML file in the plugin's data folder, read with Bukkit's YamlConfiguration (keeps comments). */
public final class BukkitConfigFile implements ConfigFile {
    private final Plugin plugin;
    private final File file;
    private final YamlConfiguration yaml;

    private BukkitConfigFile(Plugin plugin, File file, YamlConfiguration yaml) {
        this.plugin = plugin;
        this.file = file;
        this.yaml = yaml;
    }

    /**
     * Loads {@code fileName}, first copying the bundled copy into the data folder if missing.
     *
     * @param withDefaults fall back to the bundled copy for keys the user's file lacks
     */
    public static BukkitConfigFile load(Plugin plugin, String fileName, boolean withDefaults) {
        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            plugin.saveResource(fileName, false);
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (withDefaults) {
            InputStream defaults = plugin.getResource(fileName);
            if (defaults != null) {
                yaml.setDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(defaults, StandardCharsets.UTF_8)));
            }
        }
        return new BukkitConfigFile(plugin, file, yaml);
    }

    @Override
    public boolean getBoolean(String path, boolean defaultValue) {
        return yaml.getBoolean(path, defaultValue);
    }

    @Override
    public @Nullable String getString(String path) {
        return yaml.getString(path);
    }

    @Override
    public void set(String path, Object value) {
        yaml.set(path, value);
    }

    @Override
    public void save() {
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save " + file.getName() + " file!", e);
        }
    }
}
