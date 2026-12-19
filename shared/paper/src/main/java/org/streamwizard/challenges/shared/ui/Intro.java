package org.streamwizard.challenges.shared.ui;

import java.util.function.BooleanSupplier;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.streamwizard.challenges.shared.ChallengeInfo;
import org.streamwizard.challenges.shared.ChallengePlugin;

/**
 * Welcome message for players who can run the challenge, the first time they join. Remembered per
 * player, so it shows once.
 */
public final class Intro {

    /** Where players get help. Shown at the bottom of the welcome message. */
    private static final String DISCORD = "discord.streamwizard.org";

    /** Ticks after joining: long enough for a new player's loading screen to be gone, so they see it. */
    private static final long DELAY = 100;
    private static final Sound DING = Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 1f, 1f);

    private final Plugin plugin;
    private final NamespacedKey seen;

    public Intro(Plugin plugin) {
        this.plugin = plugin;
        this.seen = new NamespacedKey(plugin, "intro-seen");
    }

    /**
     * For players who can run the challenge: the full welcome message on their first join, a short
     * line with buttons on every join after that.
     *
     * @param running whether the challenge runs, checked when the message is sent
     */
    public void onJoin(Player player, ChallengeInfo info, BooleanSupplier running) {
        if (!plugin.getConfig().getBoolean("intro", true)) return;
        if (!player.hasPermission(ChallengePlugin.PERMISSION)) return;
        boolean firstTime = !player.getPersistentDataContainer().has(seen);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            if (firstTime) {
                send(player, info);
                player.playSound(DING);
                player.getPersistentDataContainer().set(seen, PersistentDataType.BOOLEAN, true);
            } else {
                sendButtons(player, info, running.getAsBoolean());
            }
        }, DELAY);
    }

    /** One line: is the challenge running, and buttons to start (or stop) it and change settings. */
    public void sendButtons(Player player, ChallengeInfo info, boolean running) {
        player.sendMessage(Component.text(info.name(), NamedTextColor.GOLD, TextDecoration.BOLD)
                .append(Component.text(running ? " is running.  " : " is ready.  ", NamedTextColor.GRAY))
                .append(running
                        ? Buttons.run("Stop", NamedTextColor.RED, "/challenge stop", "Stop the challenge for everyone")
                        : button("Start", "/challenge start", "Start the challenge for everyone"))
                .append(Component.text("  "))
                .append(button("Settings", "/challenge set", "Change how the challenge works"))
                .append(Component.text("  "))
                .append(button("All commands", "/challenge help", "Every command with what it does")));
    }

    public void send(Player player, ChallengeInfo info) {
        Component message = Component.empty()
                .append(Component.text(info.name(), NamedTextColor.GOLD, TextDecoration.BOLD))
                .append(Component.text("  Thanks for playing! Made by StreamWizard.", NamedTextColor.GRAY))
                .appendNewline()
                .append(Component.text(info.tagline() + ".", NamedTextColor.YELLOW))
                .appendNewline().appendNewline()
                .append(Component.text("How it works:", NamedTextColor.WHITE));
        int number = 1;
        for (String step : info.steps()) {
            message = message.appendNewline().append(step(String.valueOf(number++), step));
        }
        message = message.appendNewline().appendNewline()
                .append(Component.text("Click a button: ", NamedTextColor.WHITE))
                .append(button("Start", "/challenge start", "Start the challenge for everyone"))
                .append(Component.text("  "))
                .append(button("Settings", "/challenge set", "Change how the challenge works"))
                .append(Component.text("  "))
                .append(button("All commands", "/challenge help", "Every command with what it does"));
        if (!info.tip().isEmpty()) {
            message = message.appendNewline().append(Component.text("Tip: " + info.tip(), NamedTextColor.GRAY));
        }
        message = message.appendNewline()
                .append(Component.text("Need help or got an idea? Join our Discord: ", NamedTextColor.GRAY))
                .append(Component.text(DISCORD, NamedTextColor.AQUA, TextDecoration.UNDERLINED)
                        .clickEvent(ClickEvent.openUrl("https://" + DISCORD))
                        .hoverEvent(HoverEvent.showText(Component.text("Open the StreamWizard Discord"))));
        player.sendMessage(message);
    }

    private static Component step(String number, String text) {
        return Component.text(" " + number + ". ", NamedTextColor.GOLD).append(Component.text(text, NamedTextColor.GRAY));
    }

    private static Component button(String label, String command, String hover) {
        return Buttons.run(label, NamedTextColor.GREEN, command, hover);
    }
}
