package org.streamwizard.challenges.gravityflip.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.client.GravityTurn;

/** Turns the camera with gravity (smoothly, see GravityTurn), so your floor is "down" on screen. */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private @Nullable Entity entity;

    @Shadow
    private float eyeHeight;

    @Shadow
    private float eyeHeightOld;

    @Shadow
    @Final
    private Quaternionf rotation;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    /** yRot/xRot are local, so tilt the finished local rotation into the world. */
    @Inject(
        method = "setRotation",
        at = @At(value = "INVOKE", target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;", shift = At.Shift.AFTER)
    )
    private void gravityflip$turnCamera(final float yRot, final float xRot, final CallbackInfo ci) {
        if (this.entity == null) {
            return;
        }
        Quaternionf turn = GravityTurn.visual(this.entity);
        if (!GravityTurn.isIdentity(turn)) {
            this.rotation.set(turn.mul(this.rotation));
        }
    }

    /** Put the eyes on the player's own up, not world up. */
    @Inject(
        method = "alignWithEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = At.Shift.AFTER)
    )
    private void gravityflip$moveEyes(final float partialTicks, final CallbackInfo ci) {
        if (this.entity == null) {
            return;
        }
        if (Gravity.isNormal(this.entity) && GravityTurn.isIdentity(GravityTurn.visual(this.entity))) {
            return;
        }
        double eyes = Mth.lerp(partialTicks, this.eyeHeightOld, this.eyeHeight);
        setPosition(GravityTurn.eyePosition(this.entity, partialTicks, eyes));
    }
}
