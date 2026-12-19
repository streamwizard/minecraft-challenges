package org.streamwizard.challenges.shared.world;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * /challenge reset world: a fresh world for a new attempt.
 *
 * <p>A loaded world can't be deleted, so this writes down the world folders and restarts the server.
 * On the next start, {@link #runPending} deletes their level folders (level.dat, dimensions, player
 * data) before the worlds load, and the server makes new ones.
 *
 * <p>Only the main world goes: the overworld, nether and end. Other worlds (a lobby, Multiverse
 * worlds) are kept, even when they live inside the main level folder.
 */
public final class WorldReset {

    private static final String MARKER = "reset-world.txt";
    private static final String RESET = "reset ";
    private static final String KEEP = "keep ";
    /** The main world's dimensions. Any other world is someone else's and stays. */
    private static final Set<String> MAIN_DIMENSIONS = Set.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end");

    private WorldReset() {}

    /** Call from onLoad, before the worlds load. Deletes the folders a reset asked for. */
    public static void runPending(JavaPlugin plugin) {
        File marker = new File(plugin.getDataFolder(), MARKER);
        if (!marker.exists()) return;
        try {
            Path container = plugin.getServer().getWorldContainer().getCanonicalFile().toPath();
            Set<Path> folders = new LinkedHashSet<>();
            List<Path> keep = new ArrayList<>();
            for (String line : Files.readAllLines(marker.toPath(), StandardCharsets.UTF_8)) {
                line = line.strip();
                if (line.startsWith(RESET)) folders.add(levelFolder(canonical(line.substring(RESET.length())), container));
                else if (line.startsWith(KEEP)) keep.add(canonical(line.substring(KEEP.length())));
            }
            for (Path folder : folders) {
                // Never delete anything outside the server folder, or the server folder itself
                if (!folder.startsWith(container) || folder.equals(container)) {
                    plugin.getLogger().warning("Not deleting " + folder + ": outside the server folder");
                    continue;
                }
                if (!Files.exists(folder)) continue;
                deleteLevel(folder, keep);
                plugin.getLogger().info("World reset: deleted " + container.relativize(folder));
            }
        } catch (IOException e) {
            plugin.getLogger().severe("World reset failed: " + e.getMessage());
        } finally {
            if (!marker.delete()) plugin.getLogger().warning("Could not delete " + marker);
        }
    }

    /** Writes down which world folders to reset and which to keep, kicks everyone and restarts the server. */
    public static void schedule(JavaPlugin plugin, String challengeName) {
        List<String> folders = new ArrayList<>();
        for (World world : plugin.getServer().getWorlds()) {
            // Picked by dimension key, so it works for both layouts: world/dimensions/minecraft/the_nether
            // since 26.x, and separate world_nether and world_the_end folders before that
            String action = MAIN_DIMENSIONS.contains(world.getKey().asString()) ? RESET : KEEP;
            folders.add(action + world.getWorldFolder().getAbsolutePath());
        }
        try {
            Files.createDirectories(plugin.getDataFolder().toPath());
            Files.write(new File(plugin.getDataFolder(), MARKER).toPath(), folders, StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not start the world reset: " + e.getMessage());
            return;
        }
        Component kick = Component.text("Making a new world for " + challengeName + ".", NamedTextColor.GOLD)
                .appendNewline()
                .append(Component.text("Rejoin in a minute.", NamedTextColor.GRAY));
        for (Player player : plugin.getServer().getOnlinePlayers()) player.kick(kick);
        plugin.getLogger().info("World reset: restarting. If the server doesn't come back by itself, start it again.");
        // Uses the restart script if the host has one, else stops the server
        plugin.getServer().restart();
    }

    /**
     * The folder with level.dat that holds this world. Since 26.x a dimension lives inside it
     * (world/dimensions/minecraft/the_nether), and the seed and player data are in the level
     * folder, so that whole folder has to go.
     */
    private static Path levelFolder(Path folder, Path container) {
        for (Path path = folder; path != null && path.startsWith(container) && !path.equals(container); path = path.getParent()) {
            if (Files.exists(path.resolve("level.dat"))) return path;
        }
        return folder;
    }

    private static Path canonical(String path) throws IOException {
        return new File(path).getCanonicalFile().toPath();
    }

    /**
     * Deletes the level folder, except other worlds inside it, then makes the empty player folders again. The server makes
     * players/data (and friends) before plugins load and won't make them again, so without them
     * player data can't be saved. Other empty folders must go: an empty dimension folder makes the
     * server crash on load.
     */
    private static void deleteLevel(Path level, List<Path> keep) throws IOException {
        Path players = level.resolve("players");
        List<Path> playerFolders = new ArrayList<>();
        if (Files.isDirectory(players)) {
            try (Stream<Path> paths = Files.walk(players)) {
                paths.filter(Files::isDirectory).forEach(playerFolders::add);
            }
        }
        try (Stream<Path> paths = Files.walk(level)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                // Skip a kept world and the folders above it
                if (keep.stream().anyMatch(k -> path.startsWith(k) || k.startsWith(path))) continue;
                Files.delete(path);
            }
        }
        for (Path folder : playerFolders) Files.createDirectories(folder);
    }
}
