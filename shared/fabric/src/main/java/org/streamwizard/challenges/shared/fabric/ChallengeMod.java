package org.streamwizard.challenges.shared.fabric;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.streamwizard.challenges.shared.fabric.command.ChallengeCommand;
import org.streamwizard.challenges.shared.fabric.command.CommandAction;
import org.streamwizard.challenges.shared.fabric.setting.Setting;
import org.streamwizard.challenges.shared.fabric.setting.SharedSettings;
import org.streamwizard.challenges.shared.fabric.ui.Buttons;
import org.streamwizard.challenges.shared.fabric.ui.Intro;
import org.streamwizard.challenges.shared.fabric.ui.Messages;

/**
 * Base class for a Fabric challenge, the same as ChallengePlugin for Paper. It gives every
 * challenge the same /challenge command:
 *
 * <ul>
 *   <li>start, stop, reset, help, intro</li>
 *   <li>set: change settings in game, grouped in categories, with tooltips and buttons</li>
 * </ul>
 *
 * <p>Plus a welcome message for ops and a JSON config. The world remembers that the challenge
 * runs, so it carries on after a restart. A challenge fills in {@link #info()},
 * {@link #challengeSettings()} and {@link #newGame()}, and can add its own commands with
 * {@link #challengeActions()}. Use it as the mod's main entrypoint.
 */
public abstract class ChallengeMod implements ModInitializer {

    /** The challenge that owns /challenge. Only one works at a time. */
    private static ChallengeMod active;

    private final String modId;
    private final Logger logger;
    private Config config;
    private Intro intro;
    private List<Setting> settings;
    private List<CommandAction> actions;
    private AttachmentType<Boolean> running;
    private MinecraftServer server;
    private Game game;

    protected ChallengeMod(String modId) {
        this.modId = modId;
        this.logger = LoggerFactory.getLogger(modId);
    }

    // ---- For the challenge to fill in ----------------------------------------------------------

    /** Name, tagline and how it works. Called each time it's shown, so it can use config values. */
    public abstract ChallengeInfo info();

    /** The challenge's own settings, in the order they're listed. Shared ones are added after. */
    protected abstract List<Setting> challengeSettings();

    /** A new game from the current config. Called on start, reset, and when a running world loads. */
    protected abstract Game newGame();

    /** Extra words after /challenge, like flip. Listed between reset and intro. */
    protected List<CommandAction> challengeActions() {
        return List.of();
    }

    /** Runs at the end of onInitialize: register the challenge's own events here. */
    protected void enable() {}

    // ---- For the challenge to use ---------------------------------------------------------------

    public final String modId() {
        return modId;
    }

    public final Logger logger() {
        return logger;
    }

    public final Config config() {
        return config;
    }

    /** The running game, or null. */
    public final Game game() {
        return game;
    }

    public final boolean running() {
        return game != null;
    }

    /** The server, or null while none runs. */
    public final MinecraftServer server() {
        return server;
    }

    /** Whether this player may run /challenge: ops. */
    public static boolean canRun(ServerPlayer player) {
        return player.level().getServer().getPlayerList().isOp(player.nameAndId());
    }

    /** Ends the game, for example when someone wins, and tells everyone why. */
    public final void end(Component message) {
        if (game == null) return;
        stopGame();
        Messages.broadcast(server, message);
    }

    // ---- Mod lifecycle -------------------------------------------------------------------------

    @Override
    public final void onInitialize() {
        if (active != null) {
            logger.error("{} and {} are both installed. Only one challenge works at a time: /challenge belongs to {}.",
                    modId, active.modId, active.modId);
            return;
        }
        active = this;
        config = new Config(modId, logger);
        running = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(modId, "running"),
                builder -> builder.persistent(Codec.BOOL));
        intro = new Intro(this);
        settings = new ArrayList<>(challengeSettings());
        settings.addAll(SharedSettings.ALL);
        actions = buildActions();

        ServerLifecycleEvents.SERVER_STARTED.register(started -> {
            server = started;
            if (started.overworld().getAttachedOrElse(running, false)) {
                game = newGame();
                game.start();
            }
        });
        // No game.stop() here: that undoes the challenge, and the world should keep it
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
            game = null;
            server = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(ticked -> {
            if (game != null) game.tick();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, joined) -> {
            if (game != null) game.showTo(handler.player);
            intro.onJoin(handler.player, joined);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (game != null && entity instanceof ServerPlayer player) game.died(player);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, selection) ->
                ChallengeCommand.register(dispatcher, this));

        enable();
        logger.info("Loaded: {}", info().tagline());
    }

    // ---- Commands -----------------------------------------------------------------------------

    /** Every word after /challenge. Used by the command. */
    public final List<CommandAction> actions() {
        return actions;
    }

    /** The action for this word, or null. Used by the command. */
    public final CommandAction action(String id) {
        return actions.stream().filter(a -> a.id().equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    private List<CommandAction> buildActions() {
        List<CommandAction> list = new ArrayList<>();
        list.add(CommandAction.of("start", "", "Start the challenge", (source, args) -> start(source)));
        list.add(CommandAction.of("stop", "", "Stop the challenge", (source, args) -> stop(source)));
        list.add(new CommandAction("set", "[category] [setting] [value]", "Change a setting. Saved to the config, works right away",
                this::setCommand, this::suggestSet));
        list.add(CommandAction.of("reset", "", "Start the game over. Keeps the world", (source, args) -> reset(source)));
        list.addAll(challengeActions());
        list.add(CommandAction.of("intro", "", "Show the welcome message again", (source, args) -> {
            ServerPlayer player = source.getPlayer();
            if (player != null) intro.send(player, info());
            else error(source, "Only players can see the intro.");
        }));
        list.add(CommandAction.of("help", "", "Show all commands", (source, args) -> help(source)));
        return List.copyOf(list);
    }

    private void start(CommandSourceStack source) {
        if (game != null) {
            error(source, "The challenge is already running.");
            return;
        }
        config.reload();
        game = newGame();
        server.overworld().setAttached(running, true);
        Messages.broadcast(server, Component.literal("Challenge started: " + info().tagline()).withStyle(ChatFormatting.GREEN));
        game.start();
    }

    private void stop(CommandSourceStack source) {
        if (game == null) {
            error(source, "The challenge isn't running.");
            return;
        }
        stopGame();
        Messages.broadcast(server, Component.literal("Challenge stopped.").withStyle(ChatFormatting.RED));
    }

    private void reset(CommandSourceStack source) {
        if (game == null) {
            error(source, "The challenge isn't running. /challenge start starts a new game.");
            return;
        }
        game.stop();
        config.reload();
        game = newGame();
        Messages.broadcast(server, Component.literal("Game reset: starting over.").withStyle(ChatFormatting.GREEN));
        game.start();
    }

    private void stopGame() {
        Game stopping = game;
        game = null;
        server.overworld().removeAttached(running);
        stopping.stop();
    }

    /** /challenge or /challenge help: every command, with a button that puts it in your chat. */
    public final void help(CommandSourceStack source) {
        MutableComponent list = Component.literal(info().name() + " commands. Click a button, or press Tab while typing:")
                .withStyle(ChatFormatting.GOLD);
        for (CommandAction action : actions) {
            String command = "/challenge " + action.id();
            list.append("\n")
                    .append(Buttons.type("Click", ChatFormatting.GREEN, command + (action.usage().isEmpty() ? "" : " "),
                            "Puts " + command + " in your chat"))
                    .append(Component.literal(" " + command + (action.usage().isEmpty() ? "" : " " + action.usage()))
                            .withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal("  " + action.description()).withStyle(ChatFormatting.GRAY));
        }
        source.sendSystemMessage(list);
    }

    // ---- /challenge set -----------------------------------------------------------------------

    private List<Setting.Category> categories() {
        Set<Setting.Category> categories = new LinkedHashSet<>();
        for (Setting setting : settings) categories.add(setting.category);
        return List.copyOf(categories);
    }

    private Setting.Category category(String id) {
        return categories().stream().filter(c -> c.id().equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    private List<Setting> settingsIn(Setting.Category category) {
        return settings.stream().filter(s -> s.category.equals(category)).toList();
    }

    private Setting setting(Setting.Category category, String id) {
        return settingsIn(category).stream().filter(s -> s.id.equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    /**
     * /challenge set                              list the categories
     * /challenge set <category>                   list its settings and values
     * /challenge set <category> <setting>         explain one, with buttons for its values
     * /challenge set <category> <setting> <value> change it
     */
    private void setCommand(CommandSourceStack source, List<String> args) {
        if (args.isEmpty()) {
            listCategories(source);
            return;
        }
        Setting.Category category = category(args.getFirst());
        if (category == null) {
            error(source, "Unknown category: " + args.getFirst() + ".");
            listCategories(source);
            return;
        }
        if (args.size() == 1) {
            listSettings(source, category);
            return;
        }
        Setting setting = setting(category, args.get(1));
        if (setting == null) {
            error(source, "No setting " + args.get(1) + " in " + category.id() + ".");
            listSettings(source, category);
            return;
        }
        if (args.size() == 2) {
            showSetting(source, setting);
            return;
        }
        set(source, setting, String.join(" ", args.subList(2, args.size())));
    }

    private void suggestSet(List<String> args, CommandAction.Suggestions out) {
        if (args.isEmpty()) {
            for (Setting.Category category : categories()) out.add(category.id(), category.description());
            return;
        }
        Setting.Category category = category(args.getFirst());
        if (category == null) return;
        if (args.size() == 1) {
            for (Setting setting : settingsIn(category)) {
                out.add(setting.id, setting.description + ". Now: " + setting.show(config));
            }
            return;
        }
        Setting setting = setting(category, args.get(1));
        if (setting == null || args.size() > 2) return;
        for (Setting.Option option : setting.suggestions(config)) out.add(option.value(), option.tooltip());
    }

    private void listCategories(CommandSourceStack source) {
        MutableComponent list = Component.literal("Settings. Click Open to see a category:").withStyle(ChatFormatting.GOLD);
        for (Setting.Category category : categories()) {
            list.append("\n")
                    .append(Buttons.run("Open", ChatFormatting.GREEN, "/challenge set " + category.id(),
                            "Show the " + category.id() + " settings"))
                    .append(Component.literal(" " + category.id()).withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal("  " + category.description()).withStyle(ChatFormatting.GRAY));
        }
        source.sendSystemMessage(list);
    }

    private void listSettings(CommandSourceStack source, Setting.Category category) {
        MutableComponent list = Component.literal(category.id() + " settings. Click Change to pick a new value:")
                .withStyle(ChatFormatting.GOLD);
        for (Setting setting : settingsIn(category)) {
            list.append("\n")
                    .append(Buttons.run("Change", ChatFormatting.GREEN, command(setting), "Show the options for " + setting.id))
                    .append(Component.literal(" " + setting.id + ": ").withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(setting.show(config)).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal("  " + setting.description).withStyle(ChatFormatting.GRAY));
        }
        list.append("\n").append(Buttons.run("Back", ChatFormatting.GRAY, "/challenge set", "All categories"));
        source.sendSystemMessage(list);
    }

    private void showSetting(CommandSourceStack source, Setting setting) {
        MutableComponent message = Component.empty()
                .append(Component.literal(setting.id).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(": " + setting.description + ".").withStyle(ChatFormatting.GRAY))
                .append("\n")
                .append(Component.literal("Now: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(setting.show(config)).withStyle(ChatFormatting.WHITE))
                .append("\n")
                .append(Component.literal("Click a value to use it:").withStyle(ChatFormatting.GRAY));
        for (Setting.Option option : setting.presets()) {
            message.append("\n")
                    .append(Buttons.run(option.value(), ChatFormatting.AQUA, command(setting) + " " + option.value(),
                            "Set " + setting.id + " to " + option.value()))
                    .append(Component.literal("  " + option.tooltip()).withStyle(ChatFormatting.GRAY));
        }
        message.append("\n")
                .append(Buttons.type("Other value", ChatFormatting.GREEN, command(setting) + " ",
                        "Type " + setting.valueHint() + ", then press Enter"))
                .append(Component.literal("  Type " + setting.valueHint()).withStyle(ChatFormatting.GRAY))
                .append("\n")
                .append(Buttons.run("Back", ChatFormatting.GRAY, "/challenge set " + setting.category.id(),
                        "All " + setting.category.id() + " settings"));
        source.sendSystemMessage(message);
    }

    /** Change the config, save it and tell the game, so it works right away. */
    private void set(CommandSourceStack source, Setting setting, String value) {
        // Reread the file first, so edits made by hand aren't overwritten
        config.reload();
        String problem = setting.set(config, value);
        if (problem != null) {
            error(source, setting.id + ": " + problem);
            return;
        }
        config.save();
        if (game != null) game.settingsChanged();
        source.sendSystemMessage(Component.literal(setting.id + " is now " + setting.show(config)
                + ". Saved to config/" + modId + ".json" + (game != null ? " and live now." : "."))
                .withStyle(ChatFormatting.GREEN));
    }

    private static String command(Setting setting) {
        return "/challenge set " + setting.category.id() + " " + setting.id;
    }

    private static void error(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
    }
}
