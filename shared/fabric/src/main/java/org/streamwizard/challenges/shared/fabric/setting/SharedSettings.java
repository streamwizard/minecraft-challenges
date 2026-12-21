package org.streamwizard.challenges.shared.fabric.setting;

import java.util.List;

/**
 * Settings every Fabric challenge has. Their keys should be in the challenge's config.json (the
 * template has them).
 */
public final class SharedSettings {

    public static final Setting.Category GENERAL = new Setting.Category("general", "Welcome message");

    public static final List<Setting> ALL = List.of(
            Setting.onOff(GENERAL, "intro", "intro", "Welcome message for ops: the rules on their first join, start buttons on every join"));

    private SharedSettings() {}
}
