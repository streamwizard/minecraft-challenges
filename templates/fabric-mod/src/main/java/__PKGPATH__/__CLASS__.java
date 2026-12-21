package __PACKAGE__;

import java.util.List;
import org.streamwizard.challenges.shared.fabric.ChallengeInfo;
import org.streamwizard.challenges.shared.fabric.ChallengeMod;
import org.streamwizard.challenges.shared.fabric.Game;
import org.streamwizard.challenges.shared.fabric.setting.Setting;
import __PACKAGE__.game.ChallengeGame;
import __PACKAGE__.settings.ChallengeSettings;

/**
 * __TITLE__
 *
 * <p>ChallengeMod (shared/fabric) already gives you /challenge start, stop, set, reset, intro and
 * help, a welcome message for ops and a JSON config. Fill in what's special here.
 */
public final class __CLASS__ extends ChallengeMod {

    public static final String MOD_ID = "__MODID__";

    public __CLASS__() {
        super(MOD_ID);
    }

    /** Shown in the welcome message, /challenge help and the start message. */
    @Override
    public ChallengeInfo info() {
        return new ChallengeInfo(
                "__NAME__",
                "__TITLE__",
                List.of(
                        "TODO: first step of the rules.",
                        "TODO: what happens every " + config().getInt("seconds") + " seconds."),
                "");
    }

    /** Settings players can change with /challenge set. Add them to config.json too. */
    @Override
    protected List<Setting> challengeSettings() {
        return ChallengeSettings.ALL;
    }

    /** A new game from the current config, on /challenge start and /challenge reset. */
    @Override
    protected Game newGame() {
        return new ChallengeGame(this);
    }
}
