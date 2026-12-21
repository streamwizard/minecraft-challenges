package org.streamwizard.challenges.shared.fabric.ui;

import com.mojang.serialization.Codec;
import java.net.URI;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.streamwizard.challenges.shared.fabric.ChallengeInfo;
import org.streamwizard.challenges.shared.fabric.ChallengeMod;

/**
 * Welcome message for ops, same as the Paper challenges: the rules with Start, Settings and
 * All commands buttons on their first join, a short line with the buttons on every join after.
 */
public final class Intro {

    /** Where players get help. Shown at the bottom of the welcome message. */
    private static final String DISCORD = "discord.streamwizard.org";

    /** Ticks after joining: long enough for the loading screen to be gone, so they see it. */
    private static final int DELAY = 100;

    private final ChallengeMod mod;
    /** Saved on the player once they saw the full welcome. */
    private final AttachmentType<Boolean> seen;
    /** Players waiting for their message: server tick to send it at. */
    private final Map<UUID, Integer> pending = new HashMap<>();

    public Intro(ChallengeMod mod) {
        this.mod = mod;
        this.seen = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(mod.modId(), "intro_seen"),
                builder -> builder.persistent(Codec.BOOL).copyOnDeath());
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    public void onJoin(ServerPlayer player, MinecraftServer server) {
        if (mod.config().getBoolean("intro", true) && ChallengeMod.canRun(player)) {
            pending.put(player.getUUID(), server.getTickCount() + DELAY);
        }
    }

    private void tick(MinecraftServer server) {
        if (pending.isEmpty()) return;
        int now = server.getTickCount();
        Iterator<Map.Entry<UUID, Integer>> it = pending.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            if (entry.getValue() > now) continue;
            it.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) continue;
            if (player.getAttachedOrElse(seen, false)) {
                sendButtons(player, mod.info(), mod.running());
            } else {
                send(player, mod.info());
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 1.0F, 1.0F);
                player.setAttached(seen, true);
            }
        }
    }

    /** One line: is the challenge running, and buttons to start (or stop) it and change settings. */
    public void sendButtons(ServerPlayer player, ChallengeInfo info, boolean running) {
        player.sendSystemMessage(Component.literal(info.name()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(running ? " is running.  " : " is ready.  ").withStyle(ChatFormatting.GRAY))
                .append(running
                        ? Buttons.run("Stop", ChatFormatting.RED, "/challenge stop", "Stop the challenge for everyone")
                        : button("Start", "/challenge start", "Start the challenge for everyone"))
                .append("  ")
                .append(button("Settings", "/challenge set", "Change how the challenge works"))
                .append("  ")
                .append(button("All commands", "/challenge help", "Every command with what it does")));
    }

    /** The full welcome message. */
    public void send(ServerPlayer player, ChallengeInfo info) {
        MutableComponent message = Component.empty()
                .append(Component.literal(info.name()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal("  Thanks for playing! Made by StreamWizard.").withStyle(ChatFormatting.GRAY))
                .append("\n")
                .append(Component.literal(info.tagline() + ".").withStyle(ChatFormatting.YELLOW))
                .append("\n\n")
                .append(Component.literal("How it works:").withStyle(ChatFormatting.WHITE));
        int number = 1;
        for (String step : info.steps()) {
            message.append("\n")
                    .append(Component.literal(" " + number++ + ". ").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(step).withStyle(ChatFormatting.GRAY));
        }
        message.append("\n\n")
                .append(Component.literal("Click a button: ").withStyle(ChatFormatting.WHITE))
                .append(button("Start", "/challenge start", "Start the challenge for everyone"))
                .append("  ")
                .append(button("Settings", "/challenge set", "Change how the challenge works"))
                .append("  ")
                .append(button("All commands", "/challenge help", "Every command with what it does"));
        if (!info.tip().isEmpty()) {
            message.append("\n").append(Component.literal("Tip: " + info.tip()).withStyle(ChatFormatting.GRAY));
        }
        message.append("\n")
                .append(Component.literal("Need help or got an idea? Join our Discord: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(DISCORD).withStyle(s -> s
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent.OpenUrl(URI.create("https://" + DISCORD)))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("Open the StreamWizard Discord")))));
        player.sendSystemMessage(message);
    }

    private static MutableComponent button(String label, String command, String hover) {
        return Buttons.run(label, ChatFormatting.GREEN, command, hover);
    }
}
