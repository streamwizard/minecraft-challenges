package org.streamwizard.challenges.randomletterblocks;

import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.streamwizard.challenges.randomletterblocks.game.Challenge;
import org.streamwizard.challenges.randomletterblocks.letters.BlockNames;
import org.streamwizard.challenges.randomletterblocks.settings.LetterSettings;
import org.streamwizard.challenges.randomletterblocks.settings.Settings;
import org.streamwizard.challenges.shared.ChallengeInfo;
import org.streamwizard.challenges.shared.ChallengePlugin;
import org.streamwizard.challenges.shared.Game;
import org.streamwizard.challenges.shared.command.CommandAction;
import org.streamwizard.challenges.shared.setting.Setting;

/**
 * Minecraft, but every minute only blocks with a random letter survive
 */
public final class RandomLetterBlocks extends ChallengePlugin {

    /** For command tooltips. Rebuilt when block-name changes. */
    private BlockNames blockNames;
    private boolean blockNamesEnglish;

    @Override
    protected ChallengeInfo info() {
        boolean startsWith = letterRule() == Settings.LetterRule.STARTS_WITH;
        return new ChallengeInfo(
                "Random Letter Blocks",
                "Minecraft, but every minute only blocks with a random letter survive",
                List.of(
                        "Play for " + getConfig().getInt("play-seconds", 60) + " seconds.",
                        "A letter shows up (each world has its own). Stand on a block that " + (startsWith ? "starts with" : "contains")
                                + " it within " + getConfig().getInt("letter-seconds", 10) + " seconds.",
                        "Every other block in your chunk turns to air. Then it starts again."),
                "/challenge test S wipes your chunk now with letter S, to try it out.");
    }

    @Override
    protected List<Setting> challengeSettings() {
        return LetterSettings.ALL;
    }

    @Override
    protected Game newGame() {
        return new Challenge(this, Settings.load(getConfig(), getLogger()));
    }

    @Override
    protected List<CommandAction> challengeActions() {
        return List.of(
                new CommandAction("skip", "[letter]", "Test: show the next letter now", this::skip, this::suggestLetters),
                new CommandAction("test", "[letter]", "Test: wipe the chunks around players now. No letter: a random one per world", this::test, this::suggestLetters));
    }

    /** /challenge skip [letter]: show the letter now. */
    private void skip(CommandSender sender, List<String> args) {
        if (!(game() instanceof Challenge challenge)) {
            sender.sendMessage(Component.text("Start the challenge first.", NamedTextColor.RED));
            return;
        }
        Character letter = letter(sender, args);
        if (letter != null || args.isEmpty()) challenge.skipToLetter(letter);
    }

    /** /challenge test [letter]: wipe the chunks around players now. Works without starting the challenge. */
    private void test(CommandSender sender, List<String> args) {
        Character letter = letter(sender, args);
        if (letter == null && !args.isEmpty()) return;
        reloadConfig();
        Challenge target = game() instanceof Challenge running ? running : new Challenge(this, Settings.load(getConfig(), getLogger()));
        // No letter: each world gets a random one from its own list
        target.testWipe(letter);
    }

    /** The letter after the command: null if there is none, or if it isn't A-Z (then the sender is told). */
    private static Character letter(CommandSender sender, List<String> args) {
        if (args.isEmpty()) return null;
        String text = args.getFirst().toUpperCase(Locale.ROOT);
        if (text.length() != 1 || text.charAt(0) < 'A' || text.charAt(0) > 'Z') {
            sender.sendMessage(Component.text("Letter must be A-Z.", NamedTextColor.RED));
            return null;
        }
        return text.charAt(0);
    }

    /** A-Z, with how many blocks match each letter. */
    private void suggestLetters(List<String> args, CommandAction.Suggestions out) {
        if (!args.isEmpty()) return;
        Settings.LetterRule rule = letterRule();
        String verb = rule == Settings.LetterRule.STARTS_WITH ? " start with " : " contain ";
        for (char letter = 'A'; letter <= 'Z'; letter++) {
            int count = blockNames().matching(letter, rule).size();
            out.add(String.valueOf(letter), count + " blocks" + verb + letter);
        }
    }

    private Settings.LetterRule letterRule() {
        return "contains".equalsIgnoreCase(getConfig().getString("letter-rule"))
                ? Settings.LetterRule.CONTAINS : Settings.LetterRule.STARTS_WITH;
    }

    private BlockNames blockNames() {
        boolean english = !"id".equalsIgnoreCase(getConfig().getString("block-name"));
        if (blockNames == null || blockNamesEnglish != english) {
            blockNames = new BlockNames(english);
            blockNamesEnglish = english;
        }
        return blockNames;
    }
}
