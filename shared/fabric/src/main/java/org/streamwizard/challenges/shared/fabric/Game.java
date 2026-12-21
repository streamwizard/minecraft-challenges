package org.streamwizard.challenges.shared.fabric;

import net.minecraft.server.level.ServerPlayer;

/**
 * One running challenge. {@link ChallengeMod} makes a new one on /challenge start and on
 * /challenge reset, and stops it on /challenge stop.
 *
 * <p>The world remembers that the challenge runs. When it loads again, a new game is made and
 * {@link #start()} runs again, so start may not undo progress kept in the world.
 */
public interface Game {

    void start();

    /** The challenge was stopped: undo everything it did to players. Not called on shutdown. */
    void stop();

    /** Every server tick (20 times a second) while the game runs. */
    default void tick() {}

    /** A player joined while the game runs. */
    default void showTo(ServerPlayer player) {}

    default void died(ServerPlayer player) {}

    /** A setting changed with /challenge set: read the config again and use it now. */
    default void settingsChanged() {}
}
