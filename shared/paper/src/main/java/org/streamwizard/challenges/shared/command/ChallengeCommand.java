package org.streamwizard.challenges.shared.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.streamwizard.challenges.shared.ChallengePlugin;

/**
 * The /challenge command.
 *
 * <p>Everything after /challenge is one argument that we split into words ourselves. Brigadier
 * can't show a tooltip on a fixed command word, only on an argument, so this way every word you
 * tab through says what it does. It also means a space at the end doesn't break the command.
 */
public final class ChallengeCommand {

    private final ChallengePlugin plugin;

    private ChallengeCommand(ChallengePlugin plugin) {
        this.plugin = plugin;
    }

    public static LiteralCommandNode<CommandSourceStack> build(ChallengePlugin plugin) {
        ChallengeCommand command = new ChallengeCommand(plugin);
        return Commands.literal("challenge")
                .requires(source -> source.getSender().hasPermission(ChallengePlugin.PERMISSION))
                .executes(ctx -> run(() -> plugin.help(sender(ctx))))
                .then(Commands.argument("command", StringArgumentType.greedyString())
                        .suggests(command::suggest)
                        .executes(ctx -> run(() -> command.execute(sender(ctx), StringArgumentType.getString(ctx, "command")))))
                .build();
    }

    private void execute(CommandSender sender, String input) {
        String[] words = input.trim().split("\\s+");
        CommandAction action = plugin.action(words[0]);
        if (action == null) {
            sender.sendMessage(Component.text("Unknown command: " + words[0] + ".", NamedTextColor.RED));
            plugin.help(sender);
            return;
        }
        action.executor().run(sender, List.of(Arrays.copyOfRange(words, 1, words.length)));
    }

    /** Suggests the word being typed, with a tooltip, based on the words before it. */
    private CompletableFuture<Suggestions> suggest(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String input = builder.getRemaining();
        int lastSpace = input.lastIndexOf(' ');
        List<String> before = lastSpace < 0 ? List.of() : List.of(input.substring(0, lastSpace).trim().split("\\s+"));
        if (before.size() == 1 && before.getFirst().isEmpty()) before = List.of();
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
                else word.suggest(value, MessageComponentSerializer.message().serialize(Component.text(tooltip)));
            }
        };

        if (before.isEmpty()) {
            for (CommandAction action : plugin.actions()) out.add(action.id(), action.description());
        } else {
            CommandAction action = plugin.action(before.getFirst());
            if (action != null) action.suggester().suggest(before.subList(1, before.size()), out);
        }
        return word.buildFuture();
    }

    private static int run(Runnable action) {
        action.run();
        return Command.SINGLE_SUCCESS;
    }

    private static CommandSender sender(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getSender();
    }
}
