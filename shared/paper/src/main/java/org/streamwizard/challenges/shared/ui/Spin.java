package org.streamwizard.challenges.shared.ui;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Slot machine animation: flicks through random options in the title with rising clicks, then
 * runs {@code done}. Use it before showing something picked at random.
 */
public final class Spin {

    private static final Key CLICK = Key.key("block.note_block.hat");

    private Spin() {}

    /**
     * @param faces what to flick through
     * @param frames how many to show
     * @param ticksPerFrame ticks between them
     * @return the task, to cancel it early
     */
    public static BukkitTask run(Plugin plugin, Audience audience, List<String> faces, int frames, int ticksPerFrame, Runnable done) {
        int[] frame = {0};
        BukkitTask[] task = new BukkitTask[1];
        task[0] = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (frame[0] == frames) {
                task[0].cancel();
                done.run();
                return;
            }
            String face = faces.get(ThreadLocalRandom.current().nextInt(faces.size()));
            audience.showTitle(Title.title(Component.text(face, NamedTextColor.GRAY, TextDecoration.BOLD), Component.empty(),
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(500), Duration.ZERO)));
            // Rising pitch, like a wheel slowing down
            audience.playSound(Sound.sound(CLICK, Sound.Source.MASTER, 1f, 0.8f + frame[0] * 0.08f));
            frame[0]++;
        }, 0, ticksPerFrame);
        return task[0];
    }
}
