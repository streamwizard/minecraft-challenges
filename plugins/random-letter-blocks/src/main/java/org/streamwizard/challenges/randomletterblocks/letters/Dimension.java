package org.streamwizard.challenges.randomletterblocks.letters;

import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * The three kinds of world. Each has its own letter list and its own letter every round, because
 * they're made of very different blocks: the Nether is mostly Netherrack, the End is End Stone.
 */
public enum Dimension {
    OVERWORLD("overworld", "Overworld"),
    NETHER("nether", "Nether"),
    END("end", "End");

    /** Key in config.yml (letters.overworld) and the setting name. */
    public final String id;
    public final String displayName;

    Dimension(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    /** Custom worlds count by their environment, so a lobby or a second overworld is OVERWORLD. */
    public static Dimension of(World world) {
        return switch (world.getEnvironment()) {
            case NETHER -> NETHER;
            case THE_END -> END;
            default -> OVERWORLD;
        };
    }

    public static Dimension of(Player player) {
        return of(player.getWorld());
    }
}
