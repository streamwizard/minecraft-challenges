package org.streamwizard.challenges.randomletterblocks.settings;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.streamwizard.challenges.randomletterblocks.letters.Dimension;

/**
 * Values from config.yml, read once on /challenge start.
 */
public record Settings(
        int playSeconds,
        int letterSeconds,
        LetterRule letterRule,
        boolean englishNames,
        Map<Dimension, List<Character>> letters,
        int chunkRadius,
        int below,
        int above,
        Set<Material> alwaysKept,
        boolean keepBlockUnderPlayer,
        Set<Integer> countdown,
        int blocksPerTick,
        boolean applyPhysics,
        int playSecondsStep,
        int minPlaySeconds,
        boolean letterSpin,
        int hints,
        boolean wipeEffects,
        boolean scoreboard) {

    public enum LetterRule {
        STARTS_WITH("start with"),
        CONTAINS("contain");

        private final String verb;

        LetterRule(String verb) {
            this.verb = verb;
        }

        /** "start with" or "contain", for messages like "blocks that start with K". */
        public String verb() {
            return verb;
        }

        public boolean matches(String name, char letter) {
            return switch (this) {
                case STARTS_WITH -> !name.isEmpty() && name.charAt(0) == letter;
                case CONTAINS -> name.indexOf(letter) >= 0;
            };
        }
    }

    /** Default letter lists: letters with blocks that generate in that world (see config.yml). */
    private static final Map<Dimension, String> DEFAULT_LETTERS = Map.of(
            Dimension.OVERWORLD, "ABCDEFGHIJLMNOPRSTWY",
            Dimension.NETHER, "BCGLMNSTW",
            Dimension.END, "BCEO");

    /** The letters to pick from in this world. */
    public List<Character> letters(Dimension dimension) {
        return letters.get(dimension);
    }

    /** Play time in round 1, 2, 3...: shorter each round, down to the minimum. */
    public int playSeconds(int round) {
        int shortened = playSeconds - playSecondsStep * Math.max(0, round - 1);
        return Math.max(Math.min(minPlaySeconds, playSeconds), shortened);
    }

    private static List<Character> parseLetters(String text) {
        List<Character> letters = new ArrayList<>();
        for (char c : text.toUpperCase(Locale.ROOT).toCharArray()) {
            if (c >= 'A' && c <= 'Z' && !letters.contains(c)) letters.add(c);
        }
        return List.copyOf(letters);
    }

    public static Settings load(FileConfiguration config, Logger log) {
        int playSeconds = Math.max(1, config.getInt("play-seconds", 60));
        int letterSeconds = Math.max(1, config.getInt("letter-seconds", 10));

        String ruleText = config.getString("letter-rule", "starts-with").toLowerCase(Locale.ROOT);
        LetterRule rule = switch (ruleText) {
            case "starts-with" -> LetterRule.STARTS_WITH;
            case "contains" -> LetterRule.CONTAINS;
            default -> {
                log.warning("Unknown letter-rule '" + ruleText + "', using starts-with");
                yield LetterRule.STARTS_WITH;
            }
        };

        String nameText = config.getString("block-name", "english").toLowerCase(Locale.ROOT);
        if (!nameText.equals("english") && !nameText.equals("id")) {
            log.warning("Unknown block-name '" + nameText + "', using english");
        }
        boolean englishNames = !nameText.equals("id");

        Map<Dimension, List<Character>> letters = new EnumMap<>(Dimension.class);
        for (Dimension dimension : Dimension.values()) {
            // An old config has one string for every world
            String text = config.isString("letters") ? config.getString("letters")
                    : config.getString("letters." + dimension.id, DEFAULT_LETTERS.get(dimension));
            List<Character> list = parseLetters(text);
            if (list.isEmpty()) {
                log.warning("No letters A-Z in letters." + dimension.id + ", using " + DEFAULT_LETTERS.get(dimension));
                list = parseLetters(DEFAULT_LETTERS.get(dimension));
            }
            letters.put(dimension, list);
        }

        Set<Material> alwaysKept = EnumSet.noneOf(Material.class);
        for (String id : config.getStringList("always-kept")) {
            Material material = Material.matchMaterial(id);
            if (material == null || !material.isBlock()) {
                log.warning("Unknown block in always-kept: " + id);
            } else {
                alwaysKept.add(material);
            }
        }

        return new Settings(
                playSeconds,
                letterSeconds,
                rule,
                englishNames,
                Map.copyOf(letters),
                Math.max(0, config.getInt("area.chunk-radius", 0)),
                config.getInt("area.below", -1),
                config.getInt("area.above", -1),
                alwaysKept,
                config.getBoolean("keep-block-under-player", false),
                Set.copyOf(new HashSet<>(config.getIntegerList("countdown"))),
                Math.max(1, config.getInt("blocks-per-tick", 5000)),
                config.getBoolean("apply-physics", false),
                Math.max(0, config.getInt("harder.play-seconds-step", 5)),
                Math.max(1, config.getInt("harder.min-play-seconds", 20)),
                config.getBoolean("effects.letter-spin", true),
                Math.clamp(config.getInt("effects.hints", 10), 0, 15),
                config.getBoolean("effects.wipe-effects", true),
                config.getBoolean("scoreboard", true));
    }
}
