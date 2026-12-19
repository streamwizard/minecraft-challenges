package org.streamwizard.challenges.shared.setting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * A config.yml value you can change in game with {@code /challenge set <category> <setting> <value>}.
 *
 * <p>Make them with the static methods, for example:
 * <pre>{@code
 * Setting.number(ROUND, "play-seconds", "play-seconds", "Seconds of free play", 1,
 *         "30|Short rounds", "60|Default");
 * }</pre>
 * Presets are {@code "value|tooltip"}: they show up in tab completion and as buttons in chat.
 */
public final class Setting {

    /** A group of settings: {@code /challenge set <category>}. */
    public record Category(String id, String description) {}

    /** A value to suggest, with a short tooltip. */
    public record Option(String value, String tooltip) {}

    public enum Type { NUMBER, ON_OFF, CHOICE, LETTERS, NUMBER_OR_OFF, BLOCK_LIST, NUMBER_LIST }

    public final Category category;
    public final String id;
    /** Key in config.yml, like {@code safe-respawn.enabled}. */
    public final String path;
    public final Type type;
    public final String description;
    private final List<Option> presets;
    /** NUMBER and NUMBER_OR_OFF: lowest allowed. */
    private final int min;
    /** NUMBER_OR_OFF: highest allowed, and the value "on" means. */
    private final int max;
    private final int onValue;

    private Setting(Category category, String id, String path, Type type, String description,
                    int min, int max, int onValue, String... presets) {
        this.category = category;
        this.id = id;
        this.path = path;
        this.type = type;
        this.description = description;
        this.min = min;
        this.max = max;
        this.onValue = onValue;
        this.presets = type == Type.ON_OFF
                ? List.of(new Option("on", "Turn it on"), new Option("off", "Turn it off"))
                : Arrays.stream(presets).map(p -> p.split("\\|", 2)).map(p -> new Option(p[0], p.length > 1 ? p[1] : "")).toList();
    }

    /** A whole number, {@code min} or more. */
    public static Setting number(Category category, String id, String path, String description, int min, String... presets) {
        return new Setting(category, id, path, Type.NUMBER, description, min, Integer.MAX_VALUE, 0, presets);
    }

    public static Setting onOff(Category category, String id, String path, String description) {
        return new Setting(category, id, path, Type.ON_OFF, description, 0, 0, 0);
    }

    /** One of the preset values, nothing else. */
    public static Setting choice(Category category, String id, String path, String description, String... presets) {
        return new Setting(category, id, path, Type.CHOICE, description, 0, 0, 0, presets);
    }

    /** Letters A-Z, saved as one string like "ABC". */
    public static Setting letters(Category category, String id, String path, String description, String... presets) {
        return new Setting(category, id, path, Type.LETTERS, description, 0, 0, 0, presets);
    }

    /** A number 0 to {@code max}, where "off" means 0 and "on" means {@code onValue}. */
    public static Setting numberOrOff(Category category, String id, String path, String description, int onValue, int max,
                                      String... presets) {
        return new Setting(category, id, path, Type.NUMBER_OR_OFF, description, 0, max, onValue, presets);
    }

    /** Block ids, typed with commas, saved as a list. "none" for an empty list. */
    public static Setting blockList(Category category, String id, String path, String description, String... presets) {
        return new Setting(category, id, path, Type.BLOCK_LIST, description, 0, 0, 0, presets);
    }

    /** Whole numbers of 1 or more, typed with commas, saved as a list. */
    public static Setting numberList(Category category, String id, String path, String description, String... presets) {
        return new Setting(category, id, path, Type.NUMBER_LIST, description, 0, 0, 0, presets);
    }

    /** Example values with what they do. */
    public List<Option> presets() {
        return presets;
    }

    /** What you can type, for messages: "on or off", "a number", ... */
    public String valueHint() {
        return switch (type) {
            case NUMBER -> min == 0 ? "a number" : "a number, " + min + " or more";
            case ON_OFF -> "on or off";
            case CHOICE -> String.join(" or ", presets.stream().map(Option::value).toList());
            case LETTERS -> "letters, like ABCDEF";
            case NUMBER_OR_OFF -> "on, off or a number 0-" + max;
            case BLOCK_LIST -> "block ids with commas, or none";
            case NUMBER_LIST -> "numbers with commas, like 10,5,3";
        };
    }

    /** Values to suggest while typing: the current one first, then the presets. */
    public List<Option> suggestions(FileConfiguration config) {
        List<Option> options = new ArrayList<>();
        String current = show(config);
        options.add(new Option(current, "Current value"));
        for (Option preset : presets) {
            if (!preset.value().equals(current)) options.add(preset);
        }
        return options;
    }

    /** The value as you would type it. */
    public String show(FileConfiguration config) {
        return switch (type) {
            case ON_OFF -> config.getBoolean(path) ? "on" : "off";
            case NUMBER_OR_OFF -> config.getInt(path) == 0 ? "off" : String.valueOf(config.getInt(path));
            case BLOCK_LIST -> config.getStringList(path).isEmpty() ? "none" : String.join(",", config.getStringList(path));
            case NUMBER_LIST -> String.join(",", config.getIntegerList(path).stream().map(String::valueOf).toList());
            default -> String.valueOf(config.get(path));
        };
    }

    /**
     * Writes the value into the config (in memory; save it after).
     *
     * @return null when it worked, else what was wrong
     */
    public String set(FileConfiguration config, String value) {
        String text = value.trim().toLowerCase(Locale.ROOT);
        switch (type) {
            case NUMBER -> {
                Integer number = parseInt(text);
                if (number == null) return "Needs a whole number.";
                if (number < min) return "Needs " + min + " or more.";
                config.set(path, number);
            }
            case ON_OFF -> {
                Boolean on = parseOnOff(text);
                if (on == null) return "Needs on or off.";
                config.set(path, on);
            }
            case CHOICE -> {
                List<String> choices = presets.stream().map(Option::value).toList();
                if (!choices.contains(text)) return "Needs " + String.join(" or ", choices) + ".";
                config.set(path, text);
            }
            case LETTERS -> {
                String letters = value.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
                if (letters.isEmpty()) return "Needs at least one letter A-Z.";
                config.set(path, letters);
            }
            case NUMBER_OR_OFF -> {
                Boolean on = parseOnOff(text);
                Integer number = on != null ? (on ? onValue : 0) : parseInt(text);
                if (number == null || number < 0 || number > max) return "Needs on, off or a number 0-" + max + ".";
                config.set(path, number);
            }
            case BLOCK_LIST -> {
                List<String> blocks = new ArrayList<>();
                if (!text.equals("none")) {
                    for (String id : text.split("[,\\s]+")) {
                        if (id.isEmpty()) continue;
                        Material material = Material.matchMaterial(id);
                        if (material == null || !material.isBlock()) return "Unknown block: " + id;
                        blocks.add(material.getKey().getKey());
                    }
                }
                config.set(path, blocks);
            }
            case NUMBER_LIST -> {
                List<Integer> numbers = new ArrayList<>();
                for (String part : text.split("[,\\s]+")) {
                    if (part.isEmpty()) continue;
                    Integer number = parseInt(part);
                    if (number == null || number < 1) return "Needs numbers like 10,5,3,2,1.";
                    numbers.add(number);
                }
                config.set(path, numbers);
            }
        }
        return null;
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Boolean parseOnOff(String text) {
        return switch (text) {
            case "on", "true", "yes" -> true;
            case "off", "false", "no" -> false;
            default -> null;
        };
    }
}
