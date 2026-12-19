package org.streamwizard.challenges.shared;

import java.util.List;

/**
 * What a challenge is called and how it works, for the welcome message, /challenge help and
 * the start message.
 *
 * @param name short name, like "Random Letter Blocks"
 * @param tagline "Minecraft, but ..."
 * @param steps how it works, one short sentence per step
 * @param tip one line with a tip to try it out, or empty
 */
public record ChallengeInfo(String name, String tagline, List<String> steps, String tip) {}
