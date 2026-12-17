package dev.choke.portalToggler.fabric.platform;

import dev.choke.portalToggler.common.PlatformLogger;
import dev.choke.portalToggler.common.config.ConfigFile;
import org.jetbrains.annotations.Nullable;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A YAML file in the mod's config folder, read with SnakeYAML.
 *
 * <p>SnakeYAML drops comments when it writes a file, so {@link #save()} edits the changed
 * values in place, line by line, and keeps everything else (comments included) as it was.
 * Only if a changed key cannot be found that way is the whole file rewritten.
 */
public final class YamlConfigFile implements ConfigFile {
    /** {@code key: value  # comment}, capturing indent, key and the rest of the line. */
    private static final Pattern KEY_LINE = Pattern.compile("^(\\s*)([A-Za-z0-9_\\-]+)\\s*:(.*)$");
    /** A plain scalar with an optional trailing comment. */
    private static final Pattern SCALAR = Pattern.compile("^(\\s*)([^\\s#][^#]*?)(\\s+#.*)?$");

    private final Path file;
    private final PlatformLogger logger;
    private final Map<String, Object> data;
    private final @Nullable Map<String, Object> defaults;
    /** Paths changed through {@link #set} since the file was loaded or saved. */
    private final Set<String> changed = new LinkedHashSet<>();

    private YamlConfigFile(Path file, PlatformLogger logger, Map<String, Object> data, @Nullable Map<String, Object> defaults) {
        this.file = file;
        this.logger = logger;
        this.data = data;
        this.defaults = defaults;
    }

    /**
     * Loads {@code fileName} from {@code directory}, first copying the bundled copy there if missing.
     *
     * @param withDefaults fall back to the bundled copy for keys the user's file lacks
     */
    public static YamlConfigFile load(Path directory, String fileName, boolean withDefaults, PlatformLogger logger) {
        Path file = directory.resolve(fileName);
        String bundled = readBundled(fileName, logger);

        if (!Files.exists(file) && bundled != null) {
            try {
                Files.createDirectories(directory);
                Files.writeString(file, bundled, StandardCharsets.UTF_8);
            } catch (IOException e) {
                logger.error("Could not create " + file, e);
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        if (Files.exists(file)) {
            try {
                data = parse(Files.readString(file, StandardCharsets.UTF_8));
            } catch (Exception e) {
                logger.error("Could not read " + file + "; using defaults until it is fixed", e);
            }
        }

        Map<String, Object> defaults = null;
        if (withDefaults && bundled != null) {
            defaults = parse(bundled);
        }
        return new YamlConfigFile(file, logger, data, defaults);
    }

    @Override
    public boolean getBoolean(String path, boolean defaultValue) {
        return lookup(path) instanceof Boolean value ? value : defaultValue;
    }

    @Override
    public @Nullable String getString(String path) {
        Object value = lookup(path);
        return value == null || value instanceof Map ? null : value.toString();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void set(String path, Object value) {
        String[] keys = path.split("\\.");
        Map<String, Object> node = data;
        for (int i = 0; i < keys.length - 1; i++) {
            Object child = node.get(keys[i]);
            if (!(child instanceof Map)) {
                child = new LinkedHashMap<String, Object>();
                node.put(keys[i], child);
            }
            node = (Map<String, Object>) child;
        }
        node.put(keys[keys.length - 1], value);
        changed.add(path);
    }

    @Override
    public void save() {
        if (changed.isEmpty()) {
            return; // nothing to write; leave the user's file exactly as it is
        }
        try {
            String text = Files.exists(file) ? editInPlace(Files.readAllLines(file, StandardCharsets.UTF_8)) : null;
            if (text == null) {
                text = dump();
            }
            write(text);
            changed.clear();
        } catch (IOException e) {
            logger.error("Could not save " + file, e);
        }
    }

    /** @return the file with every changed value replaced, or {@code null} if one could not be found */
    private @Nullable String editInPlace(List<String> lines) {
        Set<String> remaining = new LinkedHashSet<>(changed);
        Deque<Map.Entry<Integer, String>> parents = new ArrayDeque<>();
        List<String> out = new ArrayList<>(lines.size());

        for (String line : lines) {
            Matcher key = KEY_LINE.matcher(line);
            if (line.isBlank() || line.stripLeading().startsWith("#") || !key.matches()) {
                out.add(line);
                continue;
            }

            int indent = key.group(1).length();
            while (!parents.isEmpty() && parents.peek().getKey() >= indent) {
                parents.pop();
            }
            parents.push(Map.entry(indent, key.group(2)));

            String path = pathOf(parents);
            Matcher scalar = SCALAR.matcher(key.group(3));
            if (remaining.contains(path) && scalar.matches() && isPlainScalar(lookup(path))) {
                String comment = scalar.group(3) != null ? scalar.group(3) : "";
                out.add(key.group(1) + key.group(2) + ": " + lookup(path) + comment);
                remaining.remove(path);
            } else {
                out.add(line);
            }
        }
        return remaining.isEmpty() ? String.join(System.lineSeparator(), out) + System.lineSeparator() : null;
    }

    private static String pathOf(Deque<Map.Entry<Integer, String>> parents) {
        List<String> keys = new ArrayList<>();
        parents.descendingIterator().forEachRemaining(entry -> keys.add(entry.getValue()));
        return String.join(".", keys);
    }

    private static boolean isPlainScalar(@Nullable Object value) {
        return value instanceof Boolean || value instanceof Number;
    }

    private String dump() {
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setIndent(2);
        return new Yaml(options).dump(data);
    }

    private void write(String text) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, text, StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private @Nullable Object lookup(String path) {
        Object value = lookup(data, path);
        return value != null || defaults == null ? value : lookup(defaults, path);
    }

    private static @Nullable Object lookup(Map<String, Object> root, String path) {
        Object node = root;
        for (String key : path.split("\\.")) {
            if (!(node instanceof Map<?, ?> map)) {
                return null;
            }
            node = map.get(key);
        }
        return node;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> parse(String text) {
        Object loaded = new Yaml(new SafeConstructor(new LoaderOptions())).load(text);
        return loaded instanceof Map ? new LinkedHashMap<>((Map<String, Object>) loaded) : new LinkedHashMap<>();
    }

    private static @Nullable String readBundled(String fileName, PlatformLogger logger) {
        try (InputStream in = YamlConfigFile.class.getResourceAsStream("/" + fileName)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error("Could not read bundled " + fileName, e);
            return null;
        }
    }
}
