package org.streamwizard.challenges.gravityflip.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;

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

    /** Creative flying: space and shift fly along local up and down. */
    @WrapOperation(
        method = "aiStep",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;addDeltaMovement(DDD)V")
    )
    private void gravityflip$flyLocalUp(
        final LocalPlayer player, final double x, final double y, final double z, final Operation<Void> original
    ) {
        Direction gravity = Gravity.of(player);
        if (gravity == Direction.DOWN) {
            original.call(player, x, y, z);
            return;
        }
        Vec3 world = GravityMath.toWorld(x, y, z, gravity);
        original.call(player, world.x, world.y, world.z);
    }
}
