package org.streamwizard.challenges.randomletterblocks.game;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.streamwizard.challenges.randomletterblocks.letters.Dimension;

/**
 * Sidebar with wipes survived per player and the round number. Deaths show in the tab list.
 * While the letter is up, the sidebar lists blocks with the letter instead.
 *
 * <p>Each world has its own scoreboard, because each world has its own letter and hints. The
 * scores are the same on all of them. Players get the scoreboard of the world they're in.
 *
 * <p>You survive a wipe if you were there when it happened and are still alive when the next letter
 * shows.
 */
final class Scores {

    /** One world's scoreboard. */
    private static final class Board {
        final Scoreboard scoreboard;
        final Objective survived;
        final Objective deaths;
        /** Shown instead of the scores while the letter is up. Null otherwise. */
        Objective hints;

        Board(Server server) {
            scoreboard = server.getScoreboardManager().getNewScoreboard();
            survived = scoreboard.registerNewObjective("survived", Criteria.DUMMY, title(1));
            survived.setDisplaySlot(DisplaySlot.SIDEBAR);
            deaths = scoreboard.registerNewObjective("deaths", Criteria.DUMMY, Component.text("Deaths"));
            deaths.setDisplaySlot(DisplaySlot.PLAYER_LIST);
        }
    }

    private final Server server;
    private final Map<Dimension, Board> boards = new EnumMap<>(Dimension.class);
    private final Map<String, Integer> survived = new HashMap<>();
    private final Map<String, Integer> deaths = new HashMap<>();
    /** Players in the last wipe who haven't died since. */
    private final Set<UUID> pending = new HashSet<>();

    Scores(Server server) {
        this.server = server;
        for (Dimension dimension : Dimension.values()) boards.put(dimension, new Board(server));
    }

    /** Give the player the scoreboard of the world they're in. Cheap to call every second. */
    void showTo(Player player) {
        // Show everyone at 0 from the start, not only after their first point
        if (!survived.containsKey(player.getName())) setScore(survived, player.getName(), 0, true);
        if (!deaths.containsKey(player.getName())) setScore(deaths, player.getName(), 0, false);
        Scoreboard board = boards.get(Dimension.of(player)).scoreboard;
        if (player.getScoreboard() != board) player.setScoreboard(board);
    }

    void hide() {
        for (Player player : server.getOnlinePlayers()) {
            for (Board board : boards.values()) {
                if (player.getScoreboard() == board.scoreboard) player.setScoreboard(server.getScoreboardManager().getMainScoreboard());
            }
        }
    }

    /** Swap a world's sidebar for a list of blocks with its letter, top to bottom. */
    void showHints(Dimension dimension, Component title, List<String> blocks) {
        Board board = boards.get(dimension);
        hideHints(board);
        board.hints = board.scoreboard.registerNewObjective("hints", Criteria.DUMMY, title);
        board.hints.numberFormat(NumberFormat.blank());
        int score = blocks.size();
        for (String block : blocks) board.hints.getScore(block).setScore(score--);
        board.hints.setDisplaySlot(DisplaySlot.SIDEBAR);
    }

    /** Back to the scores, in every world. */
    void hideHints() {
        for (Board board : boards.values()) hideHints(board);
    }

    private static void hideHints(Board board) {
        if (board.hints == null) return;
        board.hints.unregister();
        board.hints = null;
        board.survived.setDisplaySlot(DisplaySlot.SIDEBAR);
    }

    void round(int round) {
        for (Board board : boards.values()) board.survived.displayName(title(round));
    }

    /** A wipe just happened with these players in it. */
    void wiped(Set<UUID> players) {
        pending.clear();
        pending.addAll(players);
    }

    /** The next letter shows: everyone from the last wipe who is still alive gets a point. */
    void award() {
        for (UUID id : pending) {
            Player player = server.getPlayer(id);
            if (player != null) setScore(survived, player.getName(), survived.getOrDefault(player.getName(), 0) + 1, true);
        }
        pending.clear();
    }

    void died(Player player) {
        pending.remove(player.getUniqueId());
        setScore(deaths, player.getName(), deaths.getOrDefault(player.getName(), 0) + 1, false);
    }

    /** Sets a score on every world's scoreboard. */
    private void setScore(Map<String, Integer> scores, String name, int value, boolean isSurvived) {
        scores.put(name, value);
        for (Board board : boards.values()) {
            (isSurvived ? board.survived : board.deaths).getScore(name).setScore(value);
        }
    }

    private static Component title(int round) {
        return Component.text("Round " + round, NamedTextColor.GOLD, TextDecoration.BOLD);
    }
}
