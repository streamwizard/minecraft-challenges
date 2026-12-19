package org.streamwizard.challenges.shared;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.streamwizard.challenges.shared.command.ChallengeCommand;
import org.streamwizard.challenges.shared.command.CommandAction;
import org.streamwizard.challenges.shared.setting.Setting;
import org.streamwizard.challenges.shared.setting.SharedSettings;
import org.streamwizard.challenges.shared.ui.Buttons;
import org.streamwizard.challenges.shared.ui.Intro;
import org.streamwizard.challenges.shared.world.SafeSpawn;
import org.streamwizard.challenges.shared.world.WorldReset;

/**
 * Base class for a Paper challenge. It gives every challenge the same /challenge command:
 *
 * <ul>
 *   <li>start, stop, help, intro</li>
 *   <li>set: change settings in game, grouped in categories, with tooltips and buttons</li>
 *   <li>reset game (new {@link Game}) and reset world (fresh world after a restart)</li>
 * </ul>
 *
 * <p>Plus a welcome message for ops on their first join and safe respawn. A challenge fills in
 * {@link #info()}, {@link #challengeSettings()} and {@link #newGame()}, and can add its own
 * commands with {@link #challengeActions()}.
 */
public abstract class ChallengePlugin extends JavaPlugin implements Listener {

    /** Needed for every /challenge command. Ops have it. */
    public static final String PERMISSION = "challenge.admin";
    /** How long the Yes button for a world reset works. */
    private static final long CONFIRM_MILLIS = 30_000;

    private Game game;
    private Intro intro;
    private List<Setting> settings;
    private List<CommandAction> actions;
    private long worldResetAskedAt;

    // ---- For the challenge to fill in ----------------------------------------------------------

    /** Name, tagline and how it works. Called each time it's shown, so it can use config values. */
    protected abstract ChallengeInfo info();

    /** The challenge's own settings, in the order they're listed. Shared ones are added after. */
    protected abstract List<Setting> challengeSettings();

    /** A new game from the current config. Called on /challenge start and /challenge reset game. */
    protected abstract Game newGame();

    /** Extra words after /challenge, like test or skip. Listed between reset and intro. */
    protected List<CommandAction> challengeActions() {
        return List.of();
    }

    /** Runs at the end of onEnable. */
    protected void enable() {}

    // ---- For the challenge to use ---------------------------------------------------------------

    /** The running game, or null. */
    public final Game game() {
        return game;
    }

    // ---- Plugin lifecycle ---------------------------------------------------------------------

    @Override
    public final void onLoad() {
        // Before the worlds load: finish a world reset if one is pending
        WorldReset.runPending(this);
    }

    @Override
    public final void onEnable() {
        saveDefaultConfig();
        intro = new Intro(this);
        settings = new ArrayList<>(challengeSettings());
        settings.addAll(SharedSettings.ALL);
        actions = buildActions();
        getServer().getPluginManager().registerEvents(this, this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(ChallengeCommand.build(this), info().name() + ": start, stop, test and change settings"));
        enable();
    }

    @Override
    public final void onDisable() {
        if (game != null) {
            game.stop();
            game = null;
        }
    }

    // ---- Events -------------------------------------------------------------------------------

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // First join: the world spawn may be in a wiped chunk, so move them to solid ground
        if (!player.hasPlayedBefore()
                && player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR) {
            Location spawn = player.getLocation();
            Location safe = safeSpot(spawn);
            if (!safe.equals(spawn)) player.teleport(safe);
        }
        if (game != null) game.showTo(player);
        intro.onJoin(player, info(), () -> game != null);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (game != null) game.died(event.getPlayer());
    }

    /** Respawn on solid ground, not above a hole the challenge made. */
    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        event.setRespawnLocation(safeSpot(event.getRespawnLocation()));
    }

    /** Solid ground near this spot, using the safe-respawn settings. The spot itself if it's off. */
    private Location safeSpot(Location spot) {
        if (!getConfig().getBoolean("safe-respawn.enabled", true)) return spot;
        int radius = Math.max(0, getConfig().getInt("safe-respawn.search-radius", 256));
        Material platform = Material.matchMaterial(getConfig().getString("safe-respawn.platform-block", "glass"));
        if (platform == null || !platform.isBlock()) platform = Material.GLASS;
        return SafeSpawn.find(spot, radius, platform);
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
        list.add(CommandAction.of("start", "", "Start the challenge", (sender, args) -> start(sender)));
        list.add(CommandAction.of("stop", "", "Stop the challenge", (sender, args) -> stop(sender)));
        list.add(new CommandAction("set", "[category] [setting] [value]", "Change a setting. Saved to config.yml, works right away",
                this::setCommand, this::suggestSet));
        list.add(new CommandAction("reset", "<game|world>", "Start over: a new game, or a new world",
                this::resetCommand, (args, out) -> {
                    if (args.isEmpty()) {
                        out.add("game", "Start the game over. Keeps the world");
                        out.add("world", "Delete the world and restart the server for a new one");
                    }
                }));
        list.addAll(challengeActions());
        list.add(CommandAction.of("intro", "", "Show the welcome message again", (sender, args) -> {
            if (sender instanceof Player player) intro.send(player, info());
            else error(sender, "Only players can see the intro.");
        }));
        list.add(CommandAction.of("help", "", "Show all commands", (sender, args) -> help(sender)));
        return List.copyOf(list);
    }

    private void start(CommandSender sender) {
        if (game != null) {
            error(sender, "The challenge is already running.");
            return;
        }
        reloadConfig();
        game = newGame();
        getServer().broadcast(Component.text("Challenge started: " + info().tagline(), NamedTextColor.GREEN));
        game.start();
    }

    private void stop(CommandSender sender) {
        if (game == null) {
            error(sender, "The challenge isn't running.");
            return;
        }
        game.stop();
        game = null;
        getServer().broadcast(Component.text("Challenge stopped.", NamedTextColor.RED));
    }

    /** /challenge or /challenge help: every command, with a button that puts it in your chat. */
    public final void help(CommandSender sender) {
        Component list = Component.text(info().name() + " commands. Click a button, or press Tab while typing:", NamedTextColor.GOLD);
        for (CommandAction action : actions) {
            String command = "/challenge " + action.id();
            list = list.appendNewline()
                    .append(Buttons.type("Click", NamedTextColor.GREEN, command + (action.usage().isEmpty() ? "" : " "),
                            "Puts " + command + " in your chat"))
                    .append(Component.text(" " + command + (action.usage().isEmpty() ? "" : " " + action.usage()), NamedTextColor.YELLOW))
                    .append(Component.text("  " + action.description(), NamedTextColor.GRAY));
        }
        sender.sendMessage(list);
    }

    // ---- /challenge reset ---------------------------------------------------------------------

    private void resetCommand(CommandSender sender, List<String> args) {
        String what = args.isEmpty() ? "" : args.getFirst().toLowerCase(Locale.ROOT);
        String answer = args.size() > 1 ? args.get(1).toLowerCase(Locale.ROOT) : "";
        switch (what) {
            case "game" -> resetGame(sender);
            case "world" -> resetWorld(sender, answer);
            default -> error(sender, "Use /challenge reset game or /challenge reset world.");
        }
    }

    private void resetGame(CommandSender sender) {
        if (game == null) {
            error(sender, "The challenge isn't running. /challenge start starts a new game.");
            return;
        }
        game.stop();
        reloadConfig();
        game = newGame();
        getServer().broadcast(Component.text("Game reset: starting over.", NamedTextColor.GREEN));
        game.start();
    }

    /** Asks yes or no first, then deletes the world and restarts. */
    private void resetWorld(CommandSender sender, String answer) {
        if (answer.equals("cancel")) {
            worldResetAskedAt = 0;
            sender.sendMessage(Component.text("World reset cancelled. Nothing changed.", NamedTextColor.GREEN));
            return;
        }
        if (!answer.equals("confirm")) {
            worldResetAskedAt = System.currentTimeMillis();
            sender.sendMessage(Component.text("Make a new world?", NamedTextColor.GOLD, TextDecoration.BOLD)
                    .appendNewline()
                    .append(Component.text("This deletes the main world and restarts the server. Everyone is kicked.", NamedTextColor.RED))
                    .appendNewline()
                    .append(Component.text("Builds, inventories and progress are gone.", NamedTextColor.GRAY))
                    .appendNewline()
                    .append(Buttons.run("Yes, new world", NamedTextColor.RED, "/challenge reset world confirm",
                            "Delete the world and restart the server"))
                    .append(Component.text("   "))
                    .append(Buttons.run("No, cancel", NamedTextColor.GREEN, "/challenge reset world cancel", "Keep the world"))
                    .append(Component.text("   Yes works for 30 seconds.", NamedTextColor.GRAY)));
            return;
        }
        if (System.currentTimeMillis() - worldResetAskedAt > CONFIRM_MILLIS) {
            error(sender, "Too late or not asked. Run /challenge reset world again and click Yes within 30 seconds.");
            return;
        }
        worldResetAskedAt = 0;
        if (game != null) {
            game.stop();
            game = null;
        }
        getLogger().info(sender.getName() + " reset the world");
        WorldReset.schedule(this, info().name());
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
    private void setCommand(CommandSender sender, List<String> args) {
        if (args.isEmpty()) {
            listCategories(sender);
            return;
        }
        Setting.Category category = category(args.getFirst());
        if (category == null) {
            error(sender, "Unknown category: " + args.getFirst() + ".");
            listCategories(sender);
            return;
        }
        if (args.size() == 1) {
            listSettings(sender, category);
            return;
        }
        Setting setting = setting(category, args.get(1));
        if (setting == null) {
            error(sender, "No setting " + args.get(1) + " in " + category.id() + ".");
            listSettings(sender, category);
            return;
        }
        if (args.size() == 2) {
            showSetting(sender, setting);
            return;
        }
        set(sender, setting, String.join(" ", args.subList(2, args.size())));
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
                out.add(setting.id, setting.description + ". Now: " + setting.show(getConfig()));
            }
            return;
        }
        Setting setting = setting(category, args.get(1));
        if (setting == null || args.size() > 2) return;
        for (Setting.Option option : setting.suggestions(getConfig())) out.add(option.value(), option.tooltip());
        if (setting.type == Setting.Type.BLOCK_LIST && !out.typed().isEmpty()) suggestBlocks(out);
    }

    /** Completes the block id after the last comma. */
    private static void suggestBlocks(CommandAction.Suggestions out) {
        String typed = out.typed();
        int comma = typed.lastIndexOf(',');
        String done = typed.substring(0, comma + 1);
        String partial = typed.substring(comma + 1);
        int count = 0;
        for (Material material : Material.values()) {
            if (material.isLegacy() || !material.isBlock() || material.isAir()) continue;
            String id = material.getKey().getKey();
            if (!id.startsWith(partial)) continue;
            out.add(done + id, null);
            if (++count == 40) break;
        }
    }

    private void listCategories(CommandSender sender) {
        Component list = Component.text("Settings. Click Open to see a category:", NamedTextColor.GOLD);
        for (Setting.Category category : categories()) {
            list = list.appendNewline()
                    .append(Buttons.run("Open", NamedTextColor.GREEN, "/challenge set " + category.id(),
                            "Show the " + category.id() + " settings"))
                    .append(Component.text(" " + category.id(), NamedTextColor.YELLOW))
                    .append(Component.text("  " + category.description(), NamedTextColor.GRAY));
        }
        sender.sendMessage(list);
    }

    private void listSettings(CommandSender sender, Setting.Category category) {
        Component list = Component.text(category.id() + " settings. Click Change to pick a new value:", NamedTextColor.GOLD);
        for (Setting setting : settingsIn(category)) {
            list = list.appendNewline()
                    .append(Buttons.run("Change", NamedTextColor.GREEN, command(setting), "Show the options for " + setting.id))
                    .append(Component.text(" " + setting.id + ": ", NamedTextColor.YELLOW))
                    .append(Component.text(setting.show(getConfig()), NamedTextColor.WHITE))
                    .append(Component.text("  " + setting.description, NamedTextColor.GRAY));
        }
        list = list.appendNewline().append(Buttons.run("Back", NamedTextColor.GRAY, "/challenge set", "All categories"));
        sender.sendMessage(list);
    }

    private void showSetting(CommandSender sender, Setting setting) {
        Component message = Component.text(setting.id, NamedTextColor.GOLD, TextDecoration.BOLD)
                .append(Component.text(": " + setting.description + ".", NamedTextColor.GRAY))
                .appendNewline()
                .append(Component.text("Now: ", NamedTextColor.GRAY))
                .append(Component.text(setting.show(getConfig()), NamedTextColor.WHITE))
                .appendNewline()
                .append(Component.text("Click a value to use it:", NamedTextColor.GRAY));
        for (Setting.Option option : setting.presets()) {
            message = message.appendNewline()
                    .append(Buttons.run(option.value(), NamedTextColor.AQUA, command(setting) + " " + option.value(),
                            "Set " + setting.id + " to " + option.value()))
                    .append(Component.text("  " + option.tooltip(), NamedTextColor.GRAY));
        }
        message = message.appendNewline()
                .append(Buttons.type("Other value", NamedTextColor.GREEN, command(setting) + " ",
                        "Type " + setting.valueHint() + ", then press Enter"))
                .append(Component.text("  Type " + setting.valueHint(), NamedTextColor.GRAY))
                .appendNewline()
                .append(Buttons.run("Back", NamedTextColor.GRAY, "/challenge set " + setting.category.id(),
                        "All " + setting.category.id() + " settings"));
        sender.sendMessage(message);
    }

    /** Change config.yml, save it and tell the game, so it works right away. */
    private void set(CommandSender sender, Setting setting, String value) {
        // Reread the file first, so edits made by hand aren't overwritten
        reloadConfig();
        String problem = setting.set(getConfig(), value);
        if (problem != null) {
            error(sender, setting.id + ": " + problem);
            return;
        }
        saveConfig();
        if (game != null) game.settingsChanged();
        sender.sendMessage(Component.text(setting.id + " is now " + setting.show(getConfig())
                + ". Saved to config.yml" + (game != null ? " and live now." : "."), NamedTextColor.GREEN));
    }

    private static String command(Setting setting) {
        return "/challenge set " + setting.category.id() + " " + setting.id;
    }

    private static void error(CommandSender sender, String message) {
        sender.sendMessage(Component.text(message, NamedTextColor.RED));
    }
}
