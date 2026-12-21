package org.streamwizard.challenges.shared.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

/**
 * A challenge's settings in {@code config/<mod id>.json}, read by dotted paths like
 * {@code flip.chance}. Same idea as config.yml in a Paper challenge.
 *
 * <p>Defaults come from {@code config.json} in the mod's resources. Keys missing from the file are
 * filled in from there, so new settings show up after an update.
 */
public final class Config {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final String modId;
    private final Logger logger;
    private final Path file;
    private final JsonObject defaults;
    private JsonObject values;

    Config(String modId, Logger logger) {
        this.modId = modId;
        this.logger = logger;
        this.file = FabricLoader.getInstance().getConfigDir().resolve(modId + ".json");
        this.defaults = readDefaults();
        reload();
    }

    /** Read the file again, so edits by hand count. */
    public void reload() {
        JsonObject merged = defaults.deepCopy();
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                JsonElement read = JsonParser.parseReader(reader);
                if (read.isJsonObject()) overlay(merged, read.getAsJsonObject());
            } catch (IOException | JsonParseException | IllegalStateException e) {
                logger.warn("Could not read {}, using the defaults: {}", file, e.getMessage());
            }
        }
        values = merged;
        save();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(values) + "\n");
        } catch (IOException e) {
            logger.warn("Could not save {}: {}", file, e.getMessage());
        }
    }

    public boolean getBoolean(String path) {
        return getBoolean(path, false);
    }

    public boolean getBoolean(String path, boolean fallback) {
        JsonElement value = get(path);
        return value instanceof JsonPrimitive p && p.isBoolean() ? p.getAsBoolean() : fallback;
    }

    public int getInt(String path) {
        JsonElement value = get(path);
        return value instanceof JsonPrimitive p && p.isNumber() ? p.getAsInt() : 0;
    }

    public String getString(String path) {
        JsonElement value = get(path);
        return value instanceof JsonPrimitive p ? p.getAsString() : "";
    }

    public List<String> getStringList(String path) {
        List<String> list = new ArrayList<>();
        if (get(path) instanceof JsonArray array) {
            for (JsonElement element : array) if (element.isJsonPrimitive()) list.add(element.getAsString());
        }
        return list;
    }

    public List<Integer> getIntList(String path) {
        List<Integer> list = new ArrayList<>();
        if (get(path) instanceof JsonArray array) {
            for (JsonElement element : array) {
                if (element instanceof JsonPrimitive p && p.isNumber()) list.add(p.getAsInt());
            }
        }
        return list;
    }

    /** Sets a value in memory: a Boolean, Number, String or List of those. Save it after. */
    public void set(String path, Object value) {
        String[] keys = path.split("\\.");
        JsonObject parent = values;
        for (int i = 0; i < keys.length - 1; i++) {
            JsonObject child = parent.get(keys[i]) instanceof JsonObject existing ? existing : new JsonObject();
            parent.add(keys[i], child);
            parent = child;
        }
        parent.add(keys[keys.length - 1], toJson(value));
    }

    private JsonElement get(String path) {
        JsonElement current = values;
        for (String key : path.split("\\.")) {
            if (!(current instanceof JsonObject object)) return null;
            current = object.get(key);
        }
        return current;
    }

    private static JsonElement toJson(Object value) {
        return switch (value) {
            case Boolean b -> new JsonPrimitive(b);
            case Number n -> new JsonPrimitive(n);
            case List<?> list -> {
                JsonArray array = new JsonArray();
                for (Object item : list) array.add(toJson(item));
                yield array;
            }
            default -> new JsonPrimitive(String.valueOf(value));
        };
    }

    /** Copies what's in {@code from} over {@code into}, object by object. */
    private static void overlay(JsonObject into, JsonObject from) {
        for (Map.Entry<String, JsonElement> entry : from.entrySet()) {
            if (into.get(entry.getKey()) instanceof JsonObject inner && entry.getValue() instanceof JsonObject outer) {
                overlay(inner, outer);
            } else {
                into.add(entry.getKey(), entry.getValue().deepCopy());
            }
        }
    }

    private JsonObject readDefaults() {
        Path bundled = FabricLoader.getInstance().getModContainer(modId)
                .flatMap(mod -> mod.findPath("config.json"))
                .orElse(null);
        if (bundled == null) {
            logger.warn("{} has no config.json in its resources: no default settings", modId);
            return new JsonObject();
        }
        try (Reader reader = Files.newBufferedReader(bundled)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | JsonParseException | IllegalStateException e) {
            throw new IllegalStateException("Broken config.json in " + modId, e);
        }
    }
}
