package org.streamwizard.challenges.gravityflip;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import org.streamwizard.challenges.shared.fabric.Game;
import org.streamwizard.challenges.shared.gravity.Gravity;

/** A running game: flips gravity when a block breaks, with the chance and cooldown from the config. */
final class FlipGame implements Game {

    private final GravityFlip mod;
    /** Server tick of each player's last flip, for the cooldown. */
    private final Map<UUID, Integer> lastFlip = new HashMap<>();

    FlipGame(GravityFlip mod) {
        this.mod = mod;
    }

    @Override
    public void start() {
        lastFlip.clear();
    }

    @Override
    public void stop() {
        for (ServerPlayer player : mod.server().getPlayerList().getPlayers()) {
            Gravity.set(player, Direction.DOWN);
        }
    }

    void brokeBlock(ServerPlayer player) {
        if (player.isSpectator()) return;
        if (mod.randomPercent() >= mod.config().getInt("flip.chance")) return;
        int now = mod.server().getTickCount();
        Integer last = lastFlip.get(player.getUUID());
        if (last != null && now - last < mod.config().getInt("flip.cooldown-seconds") * 20) return;
        if (mod.flip(player)) lastFlip.put(player.getUUID(), now);
    }
}
