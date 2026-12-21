package __PACKAGE__.settings;

import java.util.List;
import org.streamwizard.challenges.shared.fabric.setting.Setting;
import org.streamwizard.challenges.shared.fabric.setting.Setting.Category;

/**
 * This challenge's settings for /challenge set, grouped in categories. Shared ones (intro) are
 * added by ChallengeMod. Every setting's path must be in config.json.
 */
public final class ChallengeSettings {

    private static final Category GAME = new Category("game", "How the challenge plays");

    public static final List<Setting> ALL = List.of(
            Setting.number(GAME, "seconds", "seconds", "Seconds between events", 1,
                    "30|Fast", "60|Default", "120|Slow"));

    private ChallengeSettings() {}
}
