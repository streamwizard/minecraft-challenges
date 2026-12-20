package org.streamwizard.challenges.gravityflip;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityCommand;

/**
 * Minecraft, but every block flips gravity
 */
public final class GravityFlip implements ModInitializer {

    public static final String MOD_ID = "gravity_flip";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        Gravity.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, selection) -> GravityCommand.register(dispatcher));
        LOGGER.info("Loaded: Minecraft, but every block flips gravity");
        // TODO (phase 4): flip gravity when a block breaks
    }
}
