package __PACKAGE__.settings;

import java.util.List;
import org.streamwizard.challenges.shared.setting.Setting.Category;
import org.streamwizard.challenges.shared.setting.Setting;

/**
 * This challenge's settings for /challenge set, grouped in categories. Shared ones (intro, safe
 * respawn) are added by ChallengePlugin. Every setting's key must be in config.yml.
 */
public final class ChallengeSettings {

    private static final Category GAME = new Category("game", "How the challenge plays");

    public static final List<Setting> ALL = List.of(
            Setting.number(GAME, "seconds", "seconds", "Seconds between events", 1,
                    "30|Fast", "60|Default", "120|Slow"));

    private ChallengeSettings() {}
}
