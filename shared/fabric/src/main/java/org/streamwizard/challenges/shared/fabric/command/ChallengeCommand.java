package org.streamwizard.challenges.shared.fabric.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.streamwizard.challenges.shared.fabric.ChallengeMod;

/**
 * The /challenge command. Ops only.
 *
 * <p>Everything after /challenge is one argument that we split into words ourselves, so every
 * word you Tab through gets a tooltip, same as the Paper challenges. Minecraft 26 only allows its
 * own argument and suggestion types, hence StringArgument and SuggestionProviders.serverOnly.
 */
public final class ChallengeCommand {

    private ChallengeCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, ChallengeMod mod) {
        dispatcher.register(Commands.literal("challenge")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .executes(ctx -> run(() -> mod.help(ctx.getSource())))
                .then(Commands.argument("command", StringArgument.greedyString())
                        .suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> suggest(mod, server, ctx, builder)))
                        .executes(ctx -> run(() -> execute(mod, ctx.getSource(), StringArgument.getString(ctx, "command"))))));
    }

    private static void execute(ChallengeMod mod, CommandSourceStack source, String input) {
        String[] words = input.trim().split("\\s+");
        CommandAction action = mod.action(words[0]);
        if (action == null) {
            source.sendFailure(Component.literal("Unknown command: " + words[0] + "."));
            mod.help(source);
            return;
        }
        action.executor().run(source, List.of(Arrays.copyOfRange(words, 1, words.length)));
    }

    /** Suggests the word being typed, with a tooltip, based on the words before it. */
    private static CompletableFuture<Suggestions> suggest(
            ChallengeMod mod, MinecraftServer server, CommandContext<? extends SuggestionContext> ctx, SuggestionsBuilder builder) {
        String input = builder.getRemaining();
        int lastSpace = input.lastIndexOf(' ');
        List<String> before = lastSpace < 0
                ? List.of()
                : Arrays.stream(input.substring(0, lastSpace).trim().split("\\s+")).filter(w -> !w.isEmpty()).toList();
        // Suggest for the last word only: start the builder where it starts
        SuggestionsBuilder word = builder.createOffset(builder.getStart() + lastSpace + 1);
        String typed = word.getRemainingLowerCase();
        CommandAction.Suggestions out = new CommandAction.Suggestions() {
            @Override
            public String typed() {
                return typed;
            }

            @Override
            public void add(String value, String tooltip) {
                if (!value.toLowerCase(Locale.ROOT).startsWith(typed)) return;
                if (tooltip == null || tooltip.isEmpty()) word.suggest(value);
                else word.suggest(value, Component.literal(tooltip));
            }
        };

        if (before.isEmpty()) {
            for (CommandAction action : mod.actions()) out.add(action.id(), action.description());
        } else {
            CommandAction action = mod.action(before.getFirst());
            if (action != null) action.suggester().suggest(before.subList(1, before.size()), out);
        }
        return word.buildFuture();
    }

    private static int run(Runnable action) {
        action.run();
        return Command.SINGLE_SUCCESS;
    }
}
