package org.streamwizard.challenges.gravityflip.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.core.Direction;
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
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;

/** Turns the camera with gravity, so your new floor is "down" on screen. */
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
        Direction gravity = Gravity.of(this.entity);
        if (gravity != Direction.DOWN) {
            this.rotation.set(GravityMath.localToWorld(gravity).mul(this.rotation));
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
        Direction gravity = Gravity.of(this.entity);
        if (gravity != Direction.DOWN) {
            double eyes = Mth.lerp(partialTicks, this.eyeHeightOld, this.eyeHeight);
            setPosition(this.entity.getPosition(partialTicks).add(GravityMath.toWorld(0.0, eyes, 0.0, gravity)));
        }
    }
}
