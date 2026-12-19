package __PACKAGE__;

import java.util.List;
import org.streamwizard.challenges.shared.ChallengeInfo;
import org.streamwizard.challenges.shared.ChallengePlugin;
import org.streamwizard.challenges.shared.Game;
import org.streamwizard.challenges.shared.setting.Setting;
import __PACKAGE__.game.ChallengeGame;
import __PACKAGE__.settings.ChallengeSettings;

/**
 * __TITLE__
 *
 * <p>ChallengePlugin (shared/paper) already gives you /challenge start, stop, set, reset, intro
 * and help, a welcome message for ops and safe respawn. Fill in what's special here.
 */
public final class __CLASS__ extends ChallengePlugin {

    /** Shown in the welcome message, /challenge help and the start message. */
    @Override
    protected ChallengeInfo info() {
        return new ChallengeInfo(
                "__NAME__",
                "__TITLE__",
                List.of(
                        "TODO: first step of the rules.",
                        "TODO: what happens every " + getConfig().getInt("seconds", 60) + " seconds."),
                "");
    }

    /** Settings players can change with /challenge set. Add them to config.yml too. */
    @Override
    protected List<Setting> challengeSettings() {
        return ChallengeSettings.ALL;
    }

    /** A new game from the current config, on /challenge start and /challenge reset game. */
    @Override
    protected Game newGame() {
        return new ChallengeGame(this);
    }
}
