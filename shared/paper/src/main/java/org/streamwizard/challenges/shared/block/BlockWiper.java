package org.streamwizard.challenges.shared.block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.ChunkSnapshot;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Turns blocks into air without lagging the server.
 *
 * <p>Chunks are copied on the main thread, scanned on another thread, and the blocks to remove are
 * then set to air a few thousand per tick. Use {@link #aroundPlayers} for the chunks around
 * everyone, then {@link #clear}.
 */
public final class BlockWiper {

    /** Part of a chunk to clear. {@code kept} holds packed positions (see {@link #pack}) that stay. */
    public record Area(World world, int chunkX, int chunkZ, int minY, int maxY, Set<Integer> kept) {}

    /** Blocks to remove in one chunk, as packed positions. */
    private record Job(World world, int chunkX, int chunkZ, int[] positions, Set<Material> survivors) {}

    /** One dust puff per this many removed blocks. Every block would flood players with packets. */
    private static final int PARTICLE_EVERY = 48;
    private static final int SOUND_EVERY = PARTICLE_EVERY * 40;
    private static final Sound CRUMBLE = Sound.sound(Key.key("block.rooted_dirt.break"), Sound.Source.BLOCK, 2f, 0.8f);

    private final Plugin plugin;
    private int blocksPerTick;
    private boolean applyPhysics;
    private boolean effects;
    /** Blocks removed so far, to space out particles and sounds. */
    private long removed;
    private final ArrayDeque<Job> jobs = new ArrayDeque<>();
    private Job current;
    private int index;
    private BukkitTask task;
    /** Bumped on cancel, so scans that finish later are dropped. */
    private int generation;

    /**
     * @param blocksPerTick most blocks removed per tick
     * @param applyPhysics update neighbours (sand falls, water flows)
     * @param effects dust and crumble sounds
     */
    public BlockWiper(Plugin plugin, int blocksPerTick, boolean applyPhysics, boolean effects) {
        this.plugin = plugin;
        this.blocksPerTick = blocksPerTick;
        this.applyPhysics = applyPhysics;
        this.effects = effects;
    }

    /** New values from /challenge set. Work already queued uses them too. */
    public void configure(int blocksPerTick, boolean applyPhysics, boolean effects) {
        this.blocksPerTick = blocksPerTick;
        this.applyPhysics = applyPhysics;
        this.effects = effects;
    }

    /** Packs a position inside a chunk into one int. y is relative to the world's min height. */
    public static int pack(int localX, int y, int localZ, World world) {
        return localX | (localZ << 4) | ((y - world.getMinHeight()) << 8);
    }

    /**
     * The chunks around every player but spectators, merged so a chunk shared by two players is
     * cleared once.
     *
     * @param chunkRadius 0 = the player's own chunk, 1 = 3x3 chunks, ...
     * @param below blocks below the feet, -1 = to the bottom of the world
     * @param above blocks above the feet, -1 = to the top of the world
     * @param keepBlockUnderPlayer keep the block each player stands on
     */
    public static List<Area> aroundPlayers(Collection<? extends Player> players, int chunkRadius, int below, int above,
                                           boolean keepBlockUnderPlayer) {
        record ChunkKey(UUID world, int x, int z) {}
        final class Builder {
            final World world;
            final int x;
            final int z;
            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            final Set<Integer> kept = new HashSet<>();

            Builder(World world, int x, int z) {
                this.world = world;
                this.x = x;
                this.z = z;
            }
        }

        Map<ChunkKey, Builder> chunks = new LinkedHashMap<>();
        for (Player player : players) {
            if (player.getGameMode() == GameMode.SPECTATOR) continue;
            Location loc = player.getLocation();
            World world = loc.getWorld();
            int worldMin = world.getMinHeight();
            int worldMax = world.getMaxHeight() - 1;
            int y = loc.getBlockY();
            int minY = below < 0 ? worldMin : Math.max(worldMin, y - below);
            int maxY = above < 0 ? worldMax : Math.min(worldMax, y + above);
            if (minY > maxY) continue;
            int chunkX = loc.getBlockX() >> 4;
            int chunkZ = loc.getBlockZ() >> 4;
            for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
                for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                    int cx = chunkX + dx;
                    int cz = chunkZ + dz;
                    Builder builder = chunks.computeIfAbsent(new ChunkKey(world.getUID(), cx, cz), k -> new Builder(world, cx, cz));
                    builder.minY = Math.min(builder.minY, minY);
                    builder.maxY = Math.max(builder.maxY, maxY);
                }
            }
            if (keepBlockUnderPlayer && y - 1 >= worldMin) {
                Builder own = chunks.get(new ChunkKey(world.getUID(), chunkX, chunkZ));
                own.kept.add(pack(loc.getBlockX() & 15, y - 1, loc.getBlockZ() & 15, world));
            }
        }
        return chunks.values().stream()
                .map(b -> new Area(b.world, b.x, b.z, b.minY, b.maxY, Set.copyOf(b.kept)))
                .toList();
    }

    /** Removes every block in the areas that isn't air or a survivor. */
    public void clear(Collection<Area> areas, Set<Material> survivors) {
        // Skip chunks that aren't loaded: loading them would lag
        List<Area> list = areas.stream()
                .filter(area -> area.world().isChunkLoaded(area.chunkX(), area.chunkZ()))
                .toList();
        if (list.isEmpty()) return;
        List<ChunkSnapshot> snapshots = new ArrayList<>(list.size());
        for (Area area : list) {
            snapshots.add(area.world().getChunkAt(area.chunkX(), area.chunkZ()).getChunkSnapshot(false, false, false));
        }
        int scanGeneration = generation;
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            List<Job> found = new ArrayList<>(list.size());
            for (int i = 0; i < list.size(); i++) {
                found.add(scan(list.get(i), snapshots.get(i), survivors));
            }
            if (!plugin.isEnabled()) return;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (scanGeneration != generation) return;
                jobs.addAll(found);
                if (task == null) task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
            });
        });
    }

    /** Runs off the main thread: only reads the snapshot. */
    private static Job scan(Area area, ChunkSnapshot snapshot, Set<Material> survivors) {
        int[] positions = new int[4096];
        int count = 0;
        // Top down, so with physics on, sand and gravel above are gone before what holds them up
        for (int y = area.maxY(); y >= area.minY(); y--) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    Material type = snapshot.getBlockType(x, y, z);
                    if (type.isAir() || survivors.contains(type)) continue;
                    int packed = pack(x, y, z, area.world());
                    if (area.kept().contains(packed)) continue;
                    if (count == positions.length) positions = Arrays.copyOf(positions, count * 2);
                    positions[count++] = packed;
                }
            }
        }
        return new Job(area.world(), area.chunkX(), area.chunkZ(), Arrays.copyOf(positions, count), survivors);
    }

    private void tick() {
        int budget = blocksPerTick;
        while (budget > 0) {
            if (current == null) {
                current = jobs.poll();
                index = 0;
                if (current == null) {
                    task.cancel();
                    task = null;
                    return;
                }
                // Don't load chunks players have left: that would lag
                if (!current.world().isChunkLoaded(current.chunkX(), current.chunkZ())) {
                    current = null;
                    continue;
                }
            }
            World world = current.world();
            int baseX = current.chunkX() << 4;
            int baseZ = current.chunkZ() << 4;
            int minY = world.getMinHeight();
            int[] positions = current.positions();
            while (budget > 0 && index < positions.length) {
                int packed = positions[index++];
                budget--;
                Block block = world.getBlockAt(baseX + (packed & 15), minY + (packed >>> 8), baseZ + ((packed >> 4) & 15));
                // Check again: the block may have changed since the scan
                Material type = block.getType();
                if (!type.isAir() && !current.survivors().contains(type)) {
                    if (effects) effects(block);
                    block.setType(Material.AIR, applyPhysics);
                }
            }
            if (index >= positions.length) current = null;
        }
    }

    /** Dust from some of the blocks, and a crumble sound now and then. Called before the block goes. */
    private void effects(Block block) {
        removed++;
        if (removed % PARTICLE_EVERY != 0) return;
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        block.getWorld().spawnParticle(Particle.BLOCK, center, 8, 0.3, 0.3, 0.3, 0, block.getBlockData());
        if (removed % SOUND_EVERY == 0) {
            float pitch = 0.6f + ThreadLocalRandom.current().nextFloat() * 0.4f;
            block.getWorld().playSound(Sound.sound(CRUMBLE).pitch(pitch).build(), center.x(), center.y(), center.z());
        }
    }

    /** Drops all pending work. */
    public void cancel() {
        generation++;
        jobs.clear();
        current = null;
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
