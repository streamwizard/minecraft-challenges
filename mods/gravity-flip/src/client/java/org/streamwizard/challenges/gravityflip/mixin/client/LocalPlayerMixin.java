package org.streamwizard.challenges.gravityflip.mixin.client;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {

    /**
     * Vanilla nudges you out of blocks along world X and Z. With turned gravity that pushes
     * you sideways off walls you stand on, so skip it.
     */
    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void gravityflip$noWorldPushOut(final double x, final double z, final CallbackInfo ci) {
        if (!Gravity.isNormal((LocalPlayer) (Object) this)) {
            ci.cancel();
        }
    }
}
