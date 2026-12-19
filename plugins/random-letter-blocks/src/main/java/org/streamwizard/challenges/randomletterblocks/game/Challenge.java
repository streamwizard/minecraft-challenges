package org.streamwizard.challenges.randomletterblocks.game;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.streamwizard.challenges.randomletterblocks.letters.BlockNames;
import org.streamwizard.challenges.randomletterblocks.letters.Dimension;
import org.streamwizard.challenges.randomletterblocks.settings.Settings;
import org.streamwizard.challenges.shared.Game;
import org.streamwizard.challenges.shared.block.BlockWiper;
import org.streamwizard.challenges.shared.ui.Spin;

/**
 * One running challenge: the round timer, the boss bars and the messages.
 *
 * <p>Each world (Overworld, Nether, End) gets its own letter every round, from its own list.
 * Players see and must stand on the letter of the world they're in.
 */
public final class Challenge implements Game {

    private static final Sound TICK = Sound.sound(Key.key("block.note_block.hat"), Sound.Source.MASTER, 1f, 1f);
    private static final Sound TIME_UP = Sound.sound(Key.key("entity.generic.explode"), Sound.Source.MASTER, 0.6f, 1f);
    /** Letter spin: frames, and ticks per frame. About 1.2 seconds in all. */
    private static final int SPIN_FRAMES = 12;
    private static final int SPIN_TICKS = 2;
    private static final Sound NEW_LETTER = Sound.sound(Key.key("block.note_block.pling"), Sound.Source.MASTER, 1f, 1.5f);

    private static final List<String> ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".chars().mapToObj(c -> String.valueOf((char) c)).toList();

    private final Plugin plugin;
    private final Server server;
    private Settings settings;
    private BlockNames names;
    private final BlockWiper wiper;
    /** One boss bar per world, since each world has its own letter. */
    private final Map<Dimension, BossBar> bars = new EnumMap<>(Dimension.class);
    /** True while the letters are shown and players look for a block to stand on. */
    private boolean letterShown;
    /** This round's letter per world. */
    private final Map<Dimension, Character> letters = new EnumMap<>(Dimension.class);
    private int remaining;
    private BukkitTask task;
    private BukkitTask spinTask;
    private int round = 1;
    /** Null when the scoreboard is off in config, or for a test wipe. */
    private Scores scores;

    public Challenge(Plugin plugin, Settings settings) {
        this.plugin = plugin;
        this.server = plugin.getServer();
        this.settings = settings;
        this.names = new BlockNames(settings.englishNames());
        this.wiper = new BlockWiper(plugin, settings.blocksPerTick(), settings.applyPhysics(), settings.wipeEffects());
        for (Dimension dimension : Dimension.values()) {
            bars.put(dimension, BossBar.bossBar(Component.empty(), 1f, BossBar.Color.GREEN, BossBar.Overlay.PROGRESS));
        }
    }

    @Override
    public void start() {
        plugin.getLogger().info("Block names: " + (settings.englishNames() ? "english" : "id")
                + " (iron_block = " + names.name(Material.IRON_BLOCK) + ")");
        if (settings.scoreboard()) scores = new Scores(server);
        for (Player player : server.getOnlinePlayers()) showTo(player);
        play();
        task = server.getScheduler().runTaskTimer(plugin, this::tick, 20, 20);
    }

    @Override
    public void stop() {
        if (task != null) task.cancel();
        if (spinTask != null) spinTask.cancel();
        wiper.cancel();
        if (scores != null) scores.hide();
        for (Player player : server.getOnlinePlayers()) {
            for (BossBar bar : bars.values()) player.hideBossBar(bar);
        }
    }

    /** The boss bar and scoreboard of the world the player is in. Also called every second, for players who changed world. */
    @Override
    public void showTo(Player player) {
        Dimension here = Dimension.of(player);
        bars.forEach((dimension, bar) -> {
            if (dimension == here) player.showBossBar(bar);
            else player.hideBossBar(bar);
        });
        if (scores != null) scores.showTo(player);
    }

    @Override
    public void died(Player player) {
        if (scores != null) scores.died(player);
    }

    @Override
    public void settingsChanged() {
        update(Settings.load(plugin.getConfig(), plugin.getLogger()));
    }

    /** New settings from /challenge set, used right away. */
    private void update(Settings next) {
        Settings old = settings;
        settings = next;
        if (next.englishNames() != old.englishNames()) names = new BlockNames(next.englishNames());
        wiper.configure(next.blocksPerTick(), next.applyPhysics(), next.wipeEffects());
        if (next.scoreboard() && scores == null && task != null) {
            scores = new Scores(server);
            scores.round(round);
            for (Player player : server.getOnlinePlayers()) scores.showTo(player);
        } else if (!next.scoreboard() && scores != null) {
            scores.hide();
            scores = null;
        }
        // Don't keep counting down from a longer time than the new one
        int max = letterShown ? next.letterSeconds() : next.playSeconds(round);
        if (remaining > max) remaining = max;
        if (task != null && spinTask == null) updateBars();
    }

    /** Test command: show the letters now, skipping the rest of the play time. A forced letter is used in every world. */
    public void skipToLetter(Character forced) {
        if (spinTask == null && !letterShown) pickLetters(forced);
    }

    /** Test command: wipe now. A forced letter is used in every world, else each world gets a random one. */
    public void testWipe(Character forced) {
        wipe(randomLetters(forced));
    }

    private void tick() {
        // Players who changed world get that world's boss bar and scoreboard
        for (Player player : server.getOnlinePlayers()) showTo(player);
        if (spinTask != null) return;
        remaining--;
        if (remaining <= 0) {
            if (letterShown) {
                wipe(letters);
                if (scores != null) {
                    scores.hideHints();
                    scores.wiped(players());
                }
                round++;
                play();
            } else {
                pickLetters(null);
            }
            return;
        }
        if (letterShown && settings.countdown().contains(remaining)) warn();
        updateBars();
    }

    /** Free time: no letter, just play. Shorter each round. */
    private void play() {
        letterShown = false;
        int seconds = settings.playSeconds(round);
        if (round > 1 && seconds < settings.playSeconds(round - 1)) {
            server.sendMessage(Component.text("Round " + round + ": only " + seconds + " seconds until the next letter.", NamedTextColor.GRAY));
        }
        remaining = seconds;
        if (scores != null) scores.round(round);
        updateBars();
    }

    /** A letter per world from its own list, or the forced letter everywhere. */
    private Map<Dimension, Character> randomLetters(Character forced) {
        Map<Dimension, Character> picked = new EnumMap<>(Dimension.class);
        for (Dimension dimension : Dimension.values()) {
            List<Character> options = settings.letters(dimension);
            picked.put(dimension, forced != null ? forced : options.get(ThreadLocalRandom.current().nextInt(options.size())));
        }
        return picked;
    }

    /** Pick the letters, with a slot machine spin first if that's on. */
    private void pickLetters(Character forced) {
        Map<Dimension, Character> picked = randomLetters(forced);
        if (!settings.letterSpin()) {
            showLetters(picked);
            return;
        }
        for (BossBar bar : bars.values()) bar.name(Component.text("Picking a letter...", NamedTextColor.WHITE));
        spinTask = Spin.run(plugin, server, ALPHABET, SPIN_FRAMES, SPIN_TICKS, () -> {
            spinTask = null;
            showLetters(picked);
        });
    }

    /** Show each player the letter of their world. They get a few seconds to stand on a block with it. */
    private void showLetters(Map<Dimension, Character> picked) {
        letters.clear();
        letters.putAll(picked);
        letterShown = true;
        remaining = settings.letterSeconds();
        // Everyone still alive since the last wipe survived it
        if (scores != null) scores.award();
        updateBars();
        for (Dimension dimension : Dimension.values()) {
            char letter = letters.get(dimension);
            List<String> hints = names.hints(letter, settings.letterRule(), settings.hints());
            // No time to read chat: put the hints in the sidebar
            if (!hints.isEmpty() && scores != null) {
                String verb = settings.letterRule() == Settings.LetterRule.STARTS_WITH ? "Starts with " : "Contains ";
                scores.showHints(dimension, Component.text(verb, NamedTextColor.GOLD, TextDecoration.BOLD).append(letterText(letter)), hints);
            }
        }
        for (Player player : server.getOnlinePlayers()) {
            char letter = letters.get(Dimension.of(player));
            player.sendMessage(Component.text("Letter: ", NamedTextColor.YELLOW)
                    .append(letterText(letter))
                    .append(Component.text(". " + task(letter) + ". You have " + remaining + " seconds!", NamedTextColor.YELLOW)));
            List<String> hints = names.hints(letter, settings.letterRule(), settings.hints());
            if (!hints.isEmpty() && scores == null) {
                player.sendMessage(Component.text("For example: " + String.join(", ", hints), NamedTextColor.GRAY));
            }
            // The letter title is the first step of the countdown: it says how long you have,
            // then the countdown titles (3, 2, 1) follow
            player.showTitle(Title.title(letterText(letter),
                    Component.text(task(letter) + ". ", NamedTextColor.YELLOW)
                            .append(Component.text(remaining + " seconds!", NamedTextColor.RED, TextDecoration.BOLD)),
                    Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(Math.min(2500, remaining * 1000L - 750)), Duration.ofMillis(250))));
            player.playSound(NEW_LETTER);
        }
    }

    private void warn() {
        for (Player player : server.getOnlinePlayers()) {
            player.showTitle(Title.title(
                    Component.text(remaining, NamedTextColor.RED, TextDecoration.BOLD),
                    Component.text(task(letters.get(Dimension.of(player))), NamedTextColor.YELLOW),
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(1000), Duration.ofMillis(250))));
            player.playSound(TICK);
        }
    }

    /** Wipes the chunks around the players in each world, with that world's letter. */
    private void wipe(Map<Dimension, Character> wipeLetters) {
        for (Dimension dimension : Dimension.values()) {
            List<Player> here = new ArrayList<>();
            for (Player player : server.getOnlinePlayers()) {
                if (Dimension.of(player) == dimension) here.add(player);
            }
            if (here.isEmpty()) continue;
            char letter = wipeLetters.get(dimension);
            Component message = Component.text("Time's up! Everything that doesn't " + settings.letterRule().verb() + " ", NamedTextColor.RED)
                    .append(letterText(letter))
                    .append(Component.text(" is gone.", NamedTextColor.RED));
            for (Player player : here) {
                player.sendMessage(message);
                player.playSound(TIME_UP);
            }

            Set<Material> survivors = EnumSet.copyOf(names.matching(letter, settings.letterRule()));
            survivors.addAll(settings.alwaysKept());
            List<BlockWiper.Area> areas = BlockWiper.aroundPlayers(here, settings.chunkRadius(),
                    settings.below(), settings.above(), settings.keepBlockUnderPlayer());
            plugin.getLogger().info(dimension.displayName + ", letter " + letter + ": " + survivors.size()
                    + " block types survive, clearing " + areas.size() + " chunks");
            wiper.clear(areas, survivors);
        }
    }

    /** Players who take part in a wipe: everyone but spectators. */
    private Set<UUID> players() {
        Set<UUID> ids = new HashSet<>();
        for (Player player : server.getOnlinePlayers()) {
            if (player.getGameMode() != GameMode.SPECTATOR) ids.add(player.getUniqueId());
        }
        return ids;
    }

    private void updateBars() {
        Component time = Component.text("  " + remaining / 60 + ":" + String.format("%02d", remaining % 60), NamedTextColor.WHITE);
        bars.forEach((dimension, bar) -> {
            if (letterShown) {
                bar.name(Component.text("Stand on ", NamedTextColor.WHITE).append(letterText(letters.get(dimension))).append(time));
                bar.progress(Math.clamp((float) remaining / settings.letterSeconds(), 0f, 1f));
                bar.color(BossBar.Color.RED);
            } else {
                bar.name(Component.text("Next letter in", NamedTextColor.WHITE).append(time));
                bar.progress(Math.clamp((float) remaining / settings.playSeconds(round), 0f, 1f));
                bar.color(BossBar.Color.GREEN);
            }
        });
    }

    private static Component letterText(char letter) {
        return Component.text(letter, NamedTextColor.GOLD, TextDecoration.BOLD);
    }

    /** "Stand on a block that starts with K". */
    private String task(char letter) {
        String verb = settings.letterRule() == Settings.LetterRule.STARTS_WITH ? "starts with" : "contains";
        return "Stand on a block that " + verb + " " + letter;
    }
}
