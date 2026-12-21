package org.streamwizard.challenges.gravityflip;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.streamwizard.challenges.shared.fabric.ChallengeInfo;
import org.streamwizard.challenges.shared.fabric.ChallengeMod;
import org.streamwizard.challenges.shared.fabric.Game;
import org.streamwizard.challenges.shared.fabric.setting.Setting;
import org.streamwizard.challenges.shared.fabric.ui.Messages;
import org.streamwizard.challenges.shared.gravity.Gravity;

/**
 * Minecraft, but every block flips gravity. Beat the Ender Dragon to win.
 *
 * <p>The /challenge command, settings and welcome message come from shared/fabric, gravity in
 * any direction from shared/fabric-gravity. This class only has the rules.
 */
public final class GravityFlip extends ChallengeMod {

    public static final String MOD_ID = "gravity_flip";

    private static final Setting.Category FLIP = new Setting.Category("flip", "When and where gravity flips");
    private static final Setting.Category DAMAGE = new Setting.Category("damage", "Damage rules");
    private static final Setting.Category EFFECTS = new Setting.Category("effects", "Title and sound on a flip");

    private static final List<String> DIRECTIONS = List.of("down", "up", "north", "south", "east", "west");

    private final RandomSource random = RandomSource.create();

    public GravityFlip() {
        super(MOD_ID);
    }

    @Override
    public ChallengeInfo info() {
        return new ChallengeInfo("Gravity Flip", "Minecraft, but every block flips gravity", List.of(
                "Every block you break flips your gravity: up, down or onto a wall.",
                "Your screen turns with you. Walls become floors, the sky becomes a pit.",
                "Beat the Ender Dragon to win. Die and you respawn with normal gravity."),
                "Try /flip to feel it before you start.");
    }

    @Override
    protected List<Setting> challengeSettings() {
        return List.of(
                Setting.range(FLIP, "chance", "flip.chance", "Chance in percent that breaking a block flips your gravity", 0, 100,
                        "100|Every block", "50|Half the blocks", "10|Now and then"),
                Setting.range(FLIP, "cooldown", "flip.cooldown-seconds", "Seconds after a flip before your gravity can flip again",
                        0, 3600, "0|No wait", "5|A short break", "30|Time to look around"),
                Setting.choiceList(FLIP, "directions", "flip.directions", "Directions gravity can flip to", DIRECTIONS, 2,
                        "down,up,north,south,east,west|All six", "down,up|Only floor and ceiling", "north,south,east,west|Only walls"),
                Setting.onOff(DAMAGE, "fall", "damage.fall", "Fall damage"),
                Setting.numberOrOff(DAMAGE, "void", "damage.void-after",
                        "Fall this many blocks without landing and the void gets you. Stops endless falls into the sky", 256, 4096,
                        "off|Never: you can fall forever", "128|Short", "256|Default", "512|Long"),
                Setting.onOff(EFFECTS, "title", "effects.title", "Big title with the new direction"),
                Setting.onOff(EFFECTS, "sound", "effects.sound", "Sound on a flip"));
    }

    @Override
    protected Game newGame() {
        return new FlipGame(this);
    }

    @Override
    protected void enable() {
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (game() instanceof FlipGame game && player instanceof ServerPlayer serverPlayer) {
                game.brokeBlock(serverPlayer);
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(running() && !config().getBoolean("damage.fall", true)
                        && entity instanceof ServerPlayer && source.is(DamageTypeTags.IS_FALL)));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (running() && entity instanceof EnderDragon) win();
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, selection) -> registerFlipCommand(dispatcher));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            // Gravity from an old game stays saved on the player: clear it
            if (!running()) Gravity.set(handler.player, Direction.DOWN);
        });
    }

    private void win() {
        for (ServerPlayer player : server().getPlayerList().getPlayers()) {
            Messages.title(player, Component.literal("You win!").withStyle(s -> s.withColor(Messages.ACCENT)),
                    Component.literal("The Ender Dragon is dead"));
        }
        end(Component.literal("The Ender Dragon is dead. Challenge complete!").withStyle(s -> s.withColor(Messages.ACCENT)));
    }

    // ---- /flip -------------------------------------------------------------------------------

    /**
     * Test command, ops only. Works without starting the challenge.
     *
     * <pre>
     * /flip                               you, a random way
     * /flip north                         you, north
     * /flip &lt;players&gt; [direction|random]  someone else, or @a for everyone
     * /flip reset [players]               back to normal gravity
     * </pre>
     */
    private void registerFlipCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("flip")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .executes(ctx -> flip(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException()), null))
                .then(Commands.literal("reset")
                        .executes(ctx -> reset(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayers(ctx, "players")))));

        RequiredArgumentBuilder<CommandSourceStack, ?> players = Commands.argument("players", EntityArgument.players())
                .executes(ctx -> flip(ctx.getSource(), EntityArgument.getPlayers(ctx, "players"), null))
                .then(Commands.literal("random")
                        .executes(ctx -> flip(ctx.getSource(), EntityArgument.getPlayers(ctx, "players"), null)));
        root.then(Commands.literal("random")
                .executes(ctx -> flip(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException()), null)));
        for (Direction direction : Direction.values()) {
            root.then(Commands.literal(direction.getSerializedName())
                    .executes(ctx -> flip(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException()), direction)));
            players.then(Commands.literal(direction.getSerializedName())
                    .executes(ctx -> flip(ctx.getSource(), EntityArgument.getPlayers(ctx, "players"), direction)));
        }
        dispatcher.register(root.then(players));
    }

    /** Flips each player, a random way when direction is null. */
    private int flip(CommandSourceStack source, Collection<ServerPlayer> targets, Direction direction) {
        int flipped = 0;
        for (ServerPlayer player : targets) {
            Direction next = direction != null ? direction : randomDirection(player);
            if (next == null) continue;
            flip(player, next);
            flipped++;
        }
        if (flipped == 0) {
            source.sendFailure(Component.literal("No other direction to flip to. Check /challenge set flip directions."));
            return 0;
        }
        String where = direction != null ? direction.getSerializedName() : "a random way";
        source.sendSuccess(() -> Component.literal("Flipped " + names(targets) + " " + where + "."), true);
        return flipped;
    }

    private static int reset(CommandSourceStack source, Collection<ServerPlayer> targets) {
        for (ServerPlayer player : targets) Gravity.set(player, Direction.DOWN);
        source.sendSuccess(() -> Component.literal("Gravity back to normal for " + names(targets) + "."), true);
        return targets.size();
    }

    private static String names(Collection<ServerPlayer> players) {
        return players.size() == 1 ? players.iterator().next().getGameProfile().name() : players.size() + " players";
    }

    // ---- Flipping ----------------------------------------------------------------------------

    /** Flips the player's gravity to a random allowed direction that isn't the current one. */
    boolean flipRandom(ServerPlayer player) {
        Direction next = randomDirection(player);
        if (next == null) return false;
        flip(player, next);
        return true;
    }

    /** A random allowed direction that isn't the player's current one, or null if there is none. */
    private Direction randomDirection(ServerPlayer player) {
        Direction current = Gravity.of(player);
        List<Direction> choices = new ArrayList<>();
        for (Direction direction : allowedDirections()) {
            if (direction != current) choices.add(direction);
        }
        return choices.isEmpty() ? null : choices.get(random.nextInt(choices.size()));
    }

    /** Turns the player's gravity, with the title and sound if they're on. */
    private void flip(ServerPlayer player, Direction next) {
        Gravity.set(player, next);
        if (config().getBoolean("effects.title", true)) {
            Messages.title(player,
                    Component.literal(next.getSerializedName().toUpperCase(Locale.ROOT) + "!")
                            .withStyle(s -> s.withColor(Messages.ACCENT).withBold(true)),
                    Component.literal(subtitle(next)));
        }
        if (config().getBoolean("effects.sound", true)) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SHULKER_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.8F + random.nextFloat() * 0.4F);
        }
    }

    private Set<Direction> allowedDirections() {
        Set<Direction> set = EnumSet.noneOf(Direction.class);
        for (String name : config().getStringList("flip.directions")) {
            Direction direction = Direction.byName(name.toLowerCase(Locale.ROOT));
            if (direction != null) set.add(direction);
        }
        return set;
    }

    private static String subtitle(Direction direction) {
        return switch (direction) {
            case DOWN -> "↓ Back to normal ↓";
            case UP -> "↑ Hold on to something ↑";
            default -> "Walls are floors now";
        };
    }

    int randomPercent() {
        return random.nextInt(100);
    }
}
