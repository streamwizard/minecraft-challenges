package org.streamwizard.challenges.shared.fabric.command;

import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import org.streamwizard.challenges.shared.fabric.ChallengeMod;

/**
 * A word after /challenge, like {@code start} or {@code flip}. A challenge adds its own with
 * {@link ChallengeMod#challengeActions()}.
 *
 * @param id the word, like "flip"
 * @param usage what comes after it, like "[player]", or empty
 * @param description what it does, shown in /challenge help and as a tooltip
 * @param executor runs it, with the words after the id
 * @param suggester tab completion for the words after the id
 */
public record CommandAction(String id, String usage, String description, Executor executor, Suggester suggester) {

    @FunctionalInterface
    public interface Executor {
        void run(CommandSourceStack source, List<String> args);
    }

    @FunctionalInterface
    public interface Suggester {
        /**
         * @param args the words already typed after the id
         * @param out where to put suggestions for the word being typed
         */
        void suggest(List<String> args, Suggestions out);
    }

    /** Tab suggestions for the word being typed. Values that don't match what's typed are skipped. */
    public interface Suggestions {
        /** What's typed so far of this word, lower case. */
        String typed();

        void add(String value, String tooltip);
    }

    /** An action without tab completion after it. */
    public static CommandAction of(String id, String usage, String description, Executor executor) {
        return new CommandAction(id, usage, description, executor, (args, out) -> {});
    }
}
