package __PACKAGE__.game;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.streamwizard.challenges.shared.Game;

/**
 * One running game: made on /challenge start, stopped on /challenge stop.
 */
public final class ChallengeGame implements Game {

    private final Plugin plugin;
    private BukkitTask task;

    public ChallengeGame(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void start() {
        long ticks = plugin.getConfig().getInt("seconds", 60) * 20L;
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::event, ticks, ticks);
    }

    @Override
    public void stop() {
        if (task != null) task.cancel();
    }

    /** Runs every few seconds (the "seconds" setting). */
    private void event() {
        // TODO: the challenge logic
        plugin.getServer().broadcast(Component.text("Something happens!", NamedTextColor.YELLOW));
    }

    /** A setting changed with /challenge set. Restart the timer so a new time works right away. */
    @Override
    public void settingsChanged() {
        stop();
        start();
    }
}
