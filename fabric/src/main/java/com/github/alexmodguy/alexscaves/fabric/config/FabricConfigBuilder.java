package com.github.alexmodguy.alexscaves.fabric.config;

import com.github.alexmodguy.alexscaves.platform.services.IConfigBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Fabric {@link IConfigBuilder}: a file-backed TOML config mirroring the NeoForge {@code ModConfigSpec} files
 * ({@code config/alexscaves-general.toml} / {@code config/alexscaves-client.toml}) — same file names, keys,
 * sections, comments and ranges — so servers and clients can tune the identical set of options on both loaders.
 *
 * <p>Behavior mirrors NeoForge's spec handling: on first run the file is created with every default; on later
 * runs user edits are read back (clamped to each value's declared range), malformed or missing entries fall
 * back to their defaults, and the canonical file is rewritten after loading so it always carries the complete,
 * commented key set.
 *
 * <p>The file is loaded lazily on the first {@link Supplier#get()} of any of its values. By then the owning
 * config class ({@code ACServerConfig} / {@code ACClientConfig}) has finished defining every entry, and it is
 * before any read site runs — {@code BiomeGenerationConfig.reloadConfig()} in {@code AlexsCavesFabric}
 * therefore resolves against fully loaded values. A dedicated server never reads the client config, so it
 * never creates {@code alexscaves-client.toml}.
 */
public class FabricConfigBuilder implements IConfigBuilder {

    private final ConfigFile file;
    private final Deque<String> sections = new ArrayDeque<>();

    /** @param fileName file name inside the loader's config directory, e.g. {@code "alexscaves-general.toml"} */
    public FabricConfigBuilder(String fileName) {
        this.file = new ConfigFile(fileName);
    }

    @Override
    public void push(String section) {
        sections.addLast(section);
    }

    @Override
    public void pop() {
        sections.removeLast();
    }

    private String currentSection() {
        return String.join(".", sections);
    }

    @Override
    public Supplier<Double> defineDouble(String key, String comment, String translation, double defaultValue, double min, double max) {
        return file.define(new Entry<>(file, currentSection(), key, comment, "Range: " + min + " ~ " + max,
                defaultValue,
                raw -> Double.parseDouble(raw.trim()),
                value -> Math.max(min, Math.min(max, value)),
                value -> Double.toString(value)));
    }

    @Override
    public Supplier<Integer> defineInt(String key, String comment, String translation, int defaultValue, int min, int max) {
        return file.define(new Entry<>(file, currentSection(), key, comment, "Range: " + min + " ~ " + max,
                defaultValue,
                FabricConfigBuilder::parseInt,
                value -> Math.max(min, Math.min(max, value)),
                value -> Integer.toString(value)));
    }

    @Override
    public Supplier<Boolean> defineBool(String key, String comment, String translation, boolean defaultValue) {
        return file.define(new Entry<>(file, currentSection(), key, comment, null,
                defaultValue,
                FabricConfigBuilder::parseBool,
                UnaryOperator.identity(),
                value -> Boolean.toString(value)));
    }

    private static Integer parseInt(String raw) {
        String trimmed = raw.trim();
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            // Accept a decimal-typed edit of an integer key (e.g. "5.0") the way night-config would.
            return (int) Double.parseDouble(trimmed);
        }
    }

    private static Boolean parseBool(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.equals("true")) {
            return true;
        }
        if (trimmed.equals("false")) {
            return false;
        }
        throw new IllegalArgumentException("Not a boolean: " + raw);
    }

    /** One defined config value. Resolves through its owning {@link ConfigFile} on first read. */
    private static final class Entry<T> implements Supplier<T> {
        final ConfigFile file;
        final String section;
        final String key;
        final String comment;
        final String rangeComment;
        final T defaultValue;
        final Function<String, T> parser;
        final UnaryOperator<T> clamper;
        final Function<T, String> formatter;
        volatile T value;

        Entry(ConfigFile file, String section, String key, String comment, String rangeComment, T defaultValue,
              Function<String, T> parser, UnaryOperator<T> clamper, Function<T, String> formatter) {
            this.file = file;
            this.section = section;
            this.key = key;
            this.comment = comment;
            this.rangeComment = rangeComment;
            this.defaultValue = defaultValue;
            this.parser = parser;
            this.clamper = clamper;
            this.formatter = formatter;
            this.value = defaultValue;
        }

        String path() {
            return section.isEmpty() ? key : section + "." + key;
        }

        void resolve(Map<String, String> parsed) {
            String raw = parsed.get(path());
            if (raw != null) {
                try {
                    value = clamper.apply(parser.apply(raw));
                    return;
                } catch (RuntimeException e) {
                    ConfigFile.LOGGER.warn("Config {}: invalid value '{}' for {}, using default {}",
                            file.fileName, raw, path(), defaultValue);
                }
            }
            value = defaultValue;
        }

        String formattedValue() {
            return formatter.apply(value);
        }

        @Override
        public T get() {
            file.ensureLoaded();
            return value;
        }
    }

    /** The shared state of one config file: its entries in definition order, loaded at most once. */
    private static final class ConfigFile {
        static final Logger LOGGER = LoggerFactory.getLogger("alexscaves");

        final String fileName;
        final List<Entry<?>> entries = new ArrayList<>();
        volatile boolean loaded;

        ConfigFile(String fileName) {
            this.fileName = fileName;
        }

        <T> Supplier<T> define(Entry<T> entry) {
            entries.add(entry);
            return entry;
        }

        void ensureLoaded() {
            if (!loaded) {
                loadNow();
            }
        }

        synchronized void loadNow() {
            if (loaded) {
                return;
            }
            Path path = FabricLoader.getInstance().getConfigDir().resolve(fileName);
            Map<String, String> parsed = parse(path);
            for (Entry<?> entry : entries) {
                entry.resolve(parsed);
            }
            write(path);
            loaded = true;
        }

        /** Minimal TOML-subset reader: {@code [section]} tables and bare {@code key = value} pairs. */
        private Map<String, String> parse(Path path) {
            Map<String, String> values = new HashMap<>();
            if (!Files.isRegularFile(path)) {
                return values;
            }
            List<String> lines;
            try {
                lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            } catch (IOException e) {
                LOGGER.warn("Config {}: could not read, using defaults", fileName, e);
                return values;
            }
            String section = "";
            for (String rawLine : lines) {
                // A user's editor may have saved the file with a UTF-8 BOM; unstripped, it would hide the
                // first section header (a BOM-prefixed "[generation]" does not start with '[').
                if (!rawLine.isEmpty() && rawLine.charAt(0) == '\uFEFF') {
                    rawLine = rawLine.substring(1);
                }
                // None of AC's values are strings, so any '#' starts a comment.
                int commentStart = rawLine.indexOf('#');
                String line = (commentStart >= 0 ? rawLine.substring(0, commentStart) : rawLine).trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = stripQuotes(line.substring(1, line.length() - 1).trim());
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq < 0) {
                    continue;
                }
                String key = stripQuotes(line.substring(0, eq).trim());
                String value = stripQuotes(line.substring(eq + 1).trim());
                if (!key.isEmpty() && !value.isEmpty()) {
                    values.put(section.isEmpty() ? key : section + "." + key, value);
                }
            }
            return values;
        }

        private static String stripQuotes(String s) {
            if (s.length() >= 2 && (s.charAt(0) == '"' && s.charAt(s.length() - 1) == '"')) {
                return s.substring(1, s.length() - 1);
            }
            return s;
        }

        /** Writes the canonical file: every entry with its comments, grouped into sections in definition order. */
        private void write(Path path) {
            Map<String, List<Entry<?>>> bySection = new LinkedHashMap<>();
            for (Entry<?> entry : entries) {
                bySection.computeIfAbsent(entry.section, s -> new ArrayList<>()).add(entry);
            }
            StringBuilder out = new StringBuilder();
            for (Map.Entry<String, List<Entry<?>>> sectionEntries : bySection.entrySet()) {
                String section = sectionEntries.getKey();
                String indent = "";
                if (!section.isEmpty()) {
                    out.append('[').append(section).append(']').append('\n');
                    indent = "\t";
                }
                for (Entry<?> entry : sectionEntries.getValue()) {
                    for (String commentLine : entry.comment.split("\n")) {
                        out.append(indent).append('#').append(commentLine).append('\n');
                    }
                    if (entry.rangeComment != null) {
                        out.append(indent).append('#').append(entry.rangeComment).append('\n');
                    }
                    out.append(indent).append(entry.key).append(" = ").append(entry.formattedValue()).append('\n');
                }
                out.append('\n');
            }
            try {
                if (path.getParent() != null) {
                    Files.createDirectories(path.getParent());
                }
                Files.write(path, out.toString().getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                LOGGER.warn("Config {}: could not write", fileName, e);
            }
        }
    }
}
