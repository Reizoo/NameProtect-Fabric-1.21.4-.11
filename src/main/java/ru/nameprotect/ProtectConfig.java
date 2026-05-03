package ru.nameprotect;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ProtectConfig {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("nameprotect.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, String>>() {}.getType();

    private static final Map<String, String> rules = new ConcurrentHashMap<>();
    private static final Map<String, Pattern> patternCache = new ConcurrentHashMap<>();

    private ProtectConfig() {}

    public static synchronized void load() {
        rules.clear();
        patternCache.clear();
        if (!Files.exists(PATH)) {
            save();
            return;
        }
        try (Reader r = Files.newBufferedReader(PATH)) {
            Map<String, String> loaded = GSON.fromJson(r, MAP_TYPE);
            if (loaded != null) {
                loaded.forEach((k, v) -> {
                    if (k != null && !k.isEmpty() && v != null) {
                        rules.put(k.toLowerCase(Locale.ROOT), v);
                    }
                });
            }
        } catch (Exception e) {
            NameProtectClient.LOGGER.error("[NameProtect] config load failed", e);
        }
    }

    public static synchronized void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer w = Files.newBufferedWriter(PATH)) {
                GSON.toJson(new LinkedHashMap<>(rules), MAP_TYPE, w);
            }
        } catch (Exception e) {
            NameProtectClient.LOGGER.error("[NameProtect] config save failed", e);
        }
    }

    public static void set(String word, String replacement) {
        String key = word.toLowerCase(Locale.ROOT);
        rules.put(key, replacement);
        patternCache.remove(key);
        save();
    }

    public static boolean remove(String word) {
        String key = word.toLowerCase(Locale.ROOT);
        boolean removed = rules.remove(key) != null;
        patternCache.remove(key);
        if (removed) save();
        return removed;
    }

    public static Map<String, String> all() {
        return Collections.unmodifiableMap(rules);
    }

    public static String filter(String input) {
        if (input == null || input.isEmpty() || rules.isEmpty()) return input;
        String out = input;
        for (Map.Entry<String, String> e : rules.entrySet()) {
            Pattern p = patternCache.computeIfAbsent(e.getKey(),
                    k -> Pattern.compile(Pattern.quote(k), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
            out = p.matcher(out).replaceAll(Matcher.quoteReplacement(e.getValue()));
        }
        return out;
    }
}
