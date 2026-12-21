package org.streamwizard.challenges.gravityflip;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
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
import org.streamwizard.challenges.shared.fabric.command.CommandAction;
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
                "Try /challenge flip to feel it before you start.");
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
                Setting.onOff(EFFECTS, "title", "effects.title", "Big title with the new direction"),
                Setting.onOff(EFFECTS, "sound", "effects.sound", "Sound on a flip"));
    }

    @Override
    protected Game newGame() {
        return new FlipGame(this);
    }

    @Override
    protected List<CommandAction> challengeActions() {
        return List.of(new CommandAction("flip", "[player]", "Test: flip gravity now. Works without starting",
                this::flipCommand, (args, out) -> {
                    if (args.isEmpty() && server() != null) {
                        for (ServerPlayer player : server().getPlayerList().getPlayers()) {
                            out.add(player.getGameProfile().name(), "Flip this player's gravity");
                        }
                    }
                }));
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

    // ---- Flipping ----------------------------------------------------------------------------

    private void flipCommand(CommandSourceStack source, List<String> args) {
        ServerPlayer target = args.isEmpty() ? source.getPlayer() : source.getServer().getPlayerList().getPlayerByName(args.getFirst());
        if (target == null) {
            source.sendFailure(Component.literal(args.isEmpty()
                    ? "Name a player: /challenge flip <player>"
                    : "No player online called " + args.getFirst() + "."));
            return;
        }
        if (!flip(target)) {
            source.sendFailure(Component.literal("No other direction to flip to. Check /challenge set flip directions."));
        }
    }

    /** Flips the player's gravity to a random allowed direction that isn't the current one. */
    boolean flip(ServerPlayer player) {
        Direction current = Gravity.of(player);
        List<Direction> choices = new ArrayList<>();
        for (Direction direction : allowedDirections()) {
            if (direction != current) choices.add(direction);
        }
        if (choices.isEmpty()) return false;

        Direction next = choices.get(random.nextInt(choices.size()));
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
        return true;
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
