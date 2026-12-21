package __PACKAGE__.game;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.streamwizard.challenges.shared.fabric.ChallengeMod;
import org.streamwizard.challenges.shared.fabric.Game;
import org.streamwizard.challenges.shared.fabric.ui.Messages;

/**
 * One running game: made on /challenge start, stopped on /challenge stop.
 */
public final class ChallengeGame implements Game {

    private final ChallengeMod mod;
    private int ticks;

    public ChallengeGame(ChallengeMod mod) {
        this.mod = mod;
    }

    @Override
    public void start() {
        ticks = 0;
    }

    @Override
    public void stop() {
        // TODO: undo what the challenge did to players
    }

    @Override
    public void tick() {
        if (++ticks >= mod.config().getInt("seconds") * 20) {
            ticks = 0;
            event();
        }
    }

    /** Runs every few seconds (the "seconds" setting). */
    private void event() {
        // TODO: the challenge logic
        Messages.broadcast(mod.server(), Component.literal("Something happens!").withStyle(ChatFormatting.YELLOW));
    }
}
