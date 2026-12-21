package org.streamwizard.challenges.shared.gravity;

import java.util.Objects;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

/**
 * Registers the gravity attachment and the {@code /gravity} test command. A mod that nests this
 * library doesn't call anything here: Fabric runs it.
 */
public final class GravityLibrary implements ModInitializer {

    @Override
    public void onInitialize() {
        // Load the class, so the attachment is registered during mod init
        Objects.requireNonNull(Gravity.DIRECTION);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, selection) -> GravityCommand.register(dispatcher));
    }
}
