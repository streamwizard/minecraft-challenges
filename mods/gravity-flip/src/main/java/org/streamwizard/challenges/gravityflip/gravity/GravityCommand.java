package org.streamwizard.challenges.gravityflip.gravity;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Test command: {@code /gravity <direction> [players]}. Ops only.
 */
public final class GravityCommand {

    private GravityCommand() {
    }

    public static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("gravity")
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));

        for (Direction direction : Direction.values()) {
            root.then(Commands.literal(direction.getSerializedName())
                .executes(ctx -> apply(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException()), direction))
                .then(Commands.argument("players", EntityArgument.players())
                    .executes(ctx -> apply(ctx.getSource(), EntityArgument.getPlayers(ctx, "players"), direction))));
        }

        dispatcher.register(root);
    }

    private static int apply(final CommandSourceStack source, final Collection<ServerPlayer> players, final Direction direction) {
        for (ServerPlayer player : players) {
            Gravity.set(player, direction);
        }
        int count = players.size();
        source.sendSuccess(() -> Component.literal("Gravity " + direction.getSerializedName() + " for " + count + (count == 1 ? " player" : " players")), true);
        return count;
    }
}
