package dev.minecraftbut.randomletterblocks;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Minecraft, but every minute only blocks with a random letter survive
 */
public final class RandomLetterBlocks extends JavaPlugin {

    private boolean running;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register("challenge", "Start or stop the challenge", new ChallengeCommand()));
    }

    @Override
    public void onDisable() {
        stop();
    }

    private void start() {
        if (running) return;
        running = true;
        getServer().broadcast(Component.text("Challenge started: Minecraft, but every minute only blocks with a random letter survive", NamedTextColor.GREEN));
        // TODO: challenge logic
    }

    private void stop() {
        if (!running) return;
        running = false;
        getServer().broadcast(Component.text("Challenge stopped.", NamedTextColor.RED));
    }

    private final class ChallengeCommand implements BasicCommand {
        @Override
        public void execute(CommandSourceStack source, String[] args) {
            switch (args.length > 0 ? args[0] : "") {
                case "start" -> start();
                case "stop" -> stop();
                default -> source.getSender().sendMessage(Component.text("Usage: /challenge <start|stop>"));
            }
        }

        @Override
        public Collection<String> suggest(CommandSourceStack source, String[] args) {
            return List.of("start", "stop");
        }

        @Override
        public String permission() {
            return "challenge.admin";
        }
    }
}
