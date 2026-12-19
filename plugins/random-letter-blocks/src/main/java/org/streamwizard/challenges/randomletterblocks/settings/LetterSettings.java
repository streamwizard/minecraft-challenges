package org.streamwizard.challenges.randomletterblocks.settings;

import java.util.List;
import org.streamwizard.challenges.shared.setting.Setting.Category;
import org.streamwizard.challenges.shared.setting.Setting;

/**
 * This challenge's settings for /challenge set. Shared ones (intro, safe respawn) are added by
 * ChallengePlugin.
 */
public final class LetterSettings {

    private static final Category ROUND = new Category("round", "Play time, letter time and countdown");
    private static final Category LETTERS = new Category("letters", "Which letters and which blocks match");
    private static final Category AREA = new Category("area", "What gets wiped around each player");
    private static final Category EFFECTS = new Category("effects", "Hints, letter spin, wipe effects and scoreboard");
    private static final Category PERFORMANCE = new Category("performance", "Server load during the wipe");

    public static final List<Setting> ALL = List.of(
            Setting.number(ROUND, "play-seconds", "play-seconds", "Seconds of free play before the next letter", 1,
                    "30|Short rounds", "60|Default", "90|Relaxed", "120|Lots of time"),
            Setting.number(ROUND, "letter-seconds", "letter-seconds", "Seconds to stand on a block with the letter", 1,
                    "5|Very hard", "10|Default", "15|Easier", "20|Easy"),
            Setting.number(ROUND, "play-seconds-step", "harder.play-seconds-step", "Seconds less play time each round", 0,
                    "0|Same time every round", "5|Default", "10|Gets hard fast"),
            Setting.number(ROUND, "min-play-seconds", "harder.min-play-seconds", "Shortest play time a round can get", 1,
                    "10|Brutal", "20|Default", "30|Gentle"),
            Setting.numberList(ROUND, "countdown", "countdown", "Seconds left when you get a warning",
                    "10,3,2,1|Default", "10,5,3,2,1|Also at 5 seconds", "3,2,1|Last 3 seconds"),

            Setting.choice(LETTERS, "letter-rule", "letter-rule", "Which blocks survive the wipe",
                    "starts-with|Name starts with the letter: Oak Planks only on O",
                    "contains|Letter anywhere in the name: Oak Planks on O, A, K, P, L, N, S"),
            Setting.choice(LETTERS, "block-name", "block-name", "Which name the letter is checked on",
                    "english|Name in game: Block of Iron is a B",
                    "id|Block id: iron_block is an I"),
            Setting.letters(LETTERS, "overworld", "letters.overworld", "Letters to pick from in the Overworld",
                    "ABCDEFGHIJLMNOPRSTWY|Default: no rare letters (K, Q, U, V, X, Z)",
                    "ABCDEFGHIJKLMNOPQRSTUVWXYZ|All letters. U and X wipe everything"),
            Setting.letters(LETTERS, "nether", "letters.nether", "Letters to pick from in the Nether",
                    "BCGLMNSTW|Default: letters with Nether blocks. N saves Netherrack",
                    "NS|Easy: Netherrack or Soul Sand"),
            Setting.letters(LETTERS, "end", "letters.end", "Letters to pick from in the End",
                    "BCEO|Default: only E saves End Stone",
                    "E|Easy: always End Stone"),

            Setting.number(AREA, "chunk-radius", "area.chunk-radius", "Chunks wiped around each player", 0,
                    "0|Your own chunk", "1|3x3 chunks", "2|5x5 chunks"),
            Setting.number(AREA, "below", "area.below", "Blocks below your feet to wipe. -1 = all the way down", -1,
                    "-1|Down to the bottom of the world", "16|16 blocks down", "32|32 blocks down"),
            Setting.number(AREA, "above", "area.above", "Blocks above your feet to wipe. -1 = all the way up", -1,
                    "-1|Up to the top of the world", "16|16 blocks up", "32|32 blocks up"),
            Setting.blockList(AREA, "always-kept", "always-kept", "Blocks that always survive, comma separated",
                    "none|Nothing is kept", "bedrock|Keep bedrock",
                    "bedrock,end_portal_frame,end_portal,nether_portal|Bedrock and portals"),
            Setting.onOff(AREA, "keep-block-under-player", "keep-block-under-player", "Keep the block each player stands on"),

            Setting.numberOrOff(EFFECTS, "hints", "effects.hints", "Blocks with the letter listed in the sidebar", 10, 15,
                    "on|Show 10 blocks", "off|No hints", "5|Show 5 blocks", "15|Show 15 blocks"),
            Setting.onOff(EFFECTS, "letter-spin", "effects.letter-spin", "Spin through letters before the letter shows"),
            Setting.onOff(EFFECTS, "wipe-effects", "effects.wipe-effects", "Dust and crumble sounds during the wipe"),
            Setting.onOff(EFFECTS, "scoreboard", "scoreboard", "Sidebar with round and wipes survived, deaths in tab"),

            Setting.number(PERFORMANCE, "blocks-per-tick", "blocks-per-tick", "Blocks removed per tick. Lower it if the server lags", 1,
                    "1000|Slow server", "5000|Default", "10000|Fast server"),
            Setting.onOff(PERFORMANCE, "apply-physics", "apply-physics", "Sand falls and water flows after a wipe"));

    private LetterSettings() {}
}
