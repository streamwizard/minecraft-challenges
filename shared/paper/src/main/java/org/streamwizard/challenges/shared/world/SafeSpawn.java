package org.streamwizard.challenges.shared.world;

import java.util.Set;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Finds solid ground near a respawn point, so players don't respawn above a wiped chunk and fall
 * into the void.
 */
public final class SafeSpawn {

    /** Solid, but hurts to stand on. */
    private static final Set<Material> BAD_GROUND = Set.of(
            Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.POWDER_SNOW, Material.POINTED_DRIPSTONE);

    /** Blocks between sample columns. Smaller finds more spots, but checks more. */
    private static final int STEP = 2;
    /** Beyond this distance, check one column per chunk (every 16 blocks): fewer chunks to load. */
    private static final int FINE_RADIUS = 32;
    private static final int COARSE_STEP = 16;

    private SafeSpawn() {}

    /**
     * Returns the spawn point itself if it's safe, else the nearest real land within the radius
     * (a player who just died has no items, so a block in the middle of a hole doesn't help),
     * else, as a last resort, a one-block platform at the spawn point.
     *
     * <p>Close by every 2 blocks, further away once per chunk, nearest first.
     */
    public static Location find(Location spawn, int searchRadius, Material platform) {
        World world = spawn.getWorld();
        if (isSafe(spawn.getBlock())) return spawn;

        int cx = spawn.getBlockX();
        int cz = spawn.getBlockZ();
        // Square rings around the spawn point, nearest first
        for (int r = STEP; r <= searchRadius; r += r < FINE_RADIUS ? STEP : COARSE_STEP) {
            int step = r < FINE_RADIUS ? STEP : COARSE_STEP;
            for (int i = -r; i <= r; i += step) {
                Location found = column(world, cx + i, cz - r, spawn);
                if (found == null) found = column(world, cx + i, cz + r, spawn);
                if (found == null && i != -r && i != r) found = column(world, cx - r, cz + i, spawn);
                if (found == null && i != -r && i != r) found = column(world, cx + r, cz + i, spawn);
                if (found != null) return found;
            }
        }

        // No land anywhere within the radius: a platform at the spawn point, as a last resort
        // A spawn point at the bottom of the void is no use: go to sea level
        int y = spawn.getBlockY() <= world.getMinHeight() + 1 ? world.getSeaLevel() : spawn.getBlockY();
        Block ground = world.getBlockAt(cx, y - 1, cz);
        ground.setType(platform);
        world.getBlockAt(cx, y, cz).setType(Material.AIR);
        world.getBlockAt(cx, y + 1, cz).setType(Material.AIR);
        return feet(ground.getRelative(0, 1, 0), spawn);
    }

    /** A safe spot in this column, or null. */
    private static Location column(World world, int x, int z, Location spawn) {
        if (world.getEnvironment() == World.Environment.NETHER) {
            // The nether has a bedrock roof: look down from below it
            int top = Math.min(world.getLogicalHeight(), world.getMaxHeight()) - 3;
            for (int y = top; y > world.getMinHeight(); y--) {
                Block feet = world.getBlockAt(x, y, z);
                if (isSafe(feet)) return feet(feet, spawn);
            }
            return null;
        }
        // Only the surface: no respawning in caves or under water
        int ground = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        if (ground < world.getMinHeight()) return null;
        Block feet = world.getBlockAt(x, ground + 1, z);
        return isSafe(feet) ? feet(feet, spawn) : null;
    }

    /** Solid ground below, room for feet and head, no liquid. */
    private static boolean isSafe(Block feet) {
        Block ground = feet.getRelative(0, -1, 0);
        Block head = feet.getRelative(0, 1, 0);
        return ground.getType().isSolid()
                && !BAD_GROUND.contains(ground.getType())
                && feet.isPassable() && !feet.isLiquid() && feet.getType() != Material.FIRE
                && head.isPassable() && !head.isLiquid();
    }

    private static Location feet(Block feet, Location spawn) {
        return new Location(feet.getWorld(), feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, spawn.getYaw(), spawn.getPitch());
    }
}
