package org.streamwizard.challenges.shared.setting;

import java.util.List;

/**
 * Settings every challenge has. Their keys must be in the challenge's config.yml (the template
 * has them).
 */
public final class SharedSettings {

    public static final Setting.Category GENERAL = new Setting.Category("general", "Welcome message");
    public static final Setting.Category RESPAWN = new Setting.Category("respawn", "Safe respawn after the world changes");

    public static final List<Setting> ALL = List.of(
            Setting.onOff(GENERAL, "intro", "intro", "Welcome message for ops: the rules on their first join, start buttons on every join"),
            Setting.onOff(RESPAWN, "enabled", "safe-respawn.enabled", "Respawn on solid ground, not above a hole"),
            Setting.number(RESPAWN, "search-radius", "safe-respawn.search-radius", "How far to look for land on respawn, in blocks", 0,
                    "64|Close by", "256|Default", "512|Far. Loads more chunks"));

    private SharedSettings() {}
}
