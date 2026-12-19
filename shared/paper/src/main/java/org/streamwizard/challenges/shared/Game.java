package org.streamwizard.challenges.shared;

import org.bukkit.entity.Player;

/**
 * One running challenge. {@link ChallengePlugin} makes a new one on /challenge start (and on
 * /challenge reset game) and stops it on /challenge stop.
 */
public interface Game {

    void start();

    /** Undo everything shown to players: boss bars, scoreboards, tasks. */
    void stop();

    /** A player joined while the game runs: show them the boss bar and such. */
    default void showTo(Player player) {}

    default void died(Player player) {}

    /** A setting changed with /challenge set: reread the config and use it now. */
    default void settingsChanged() {}
}
