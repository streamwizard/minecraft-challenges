package org.streamwizard.challenges.gravityflip.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;

/**
 * Falling and jumping along the player's own gravity.
 *
 * <p>Vanilla's air and jump code only touches the speed through a few calls. We turn the
 * speed into local space where it is read and back into world space where it is written,
 * so the vanilla math in between (gravity, air drag, jump power) runs unchanged.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    // ---- Falling through the air -------------------------------------------------------------

    @WrapOperation(
        method = "travelInAir",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;handleRelativeFrictionAndCalculateMovement(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private Vec3 gravityflip$readAirSpeedLocal(final LivingEntity entity, final Vec3 input, final float friction, final Operation<Vec3> original) {
        Vec3 world = original.call(entity, input, friction);
        Direction gravity = Gravity.of(entity);
        return gravity == Direction.DOWN ? world : GravityMath.toLocal(world, gravity);
    }

    @WrapOperation(
        method = "travelInAir",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V")
    )
    private void gravityflip$writeAirSpeedWorld(
        final LivingEntity entity, final double x, final double y, final double z, final Operation<Void> original
    ) {
        gravityflip$setLocal(entity, x, y, z, original);
    }

    // ---- Jumping -----------------------------------------------------------------------------

    @WrapOperation(
        method = "jumpFromGround",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDeltaMovement()Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 gravityflip$readJumpSpeedLocal(final LivingEntity entity, final Operation<Vec3> original) {
        Vec3 world = original.call(entity);
        Direction gravity = Gravity.of(entity);
        return gravity == Direction.DOWN ? world : GravityMath.toLocal(world, gravity);
    }

    @WrapOperation(
        method = "jumpFromGround",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V")
    )
    private void gravityflip$writeJumpSpeedWorld(
        final LivingEntity entity, final double x, final double y, final double z, final Operation<Void> original
    ) {
        gravityflip$setLocal(entity, x, y, z, original);
    }

    /** The sprint-jump boost forward. */
    @WrapOperation(
        method = "jumpFromGround",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V")
    )
    private void gravityflip$turnSprintJumpBoost(final LivingEntity entity, final Vec3 local, final Operation<Void> original) {
        Direction gravity = Gravity.of(entity);
        original.call(entity, gravity == Direction.DOWN ? local : GravityMath.toWorld(local, gravity));
    }

    // ---- Crouching and standing up -----------------------------------------------------------

    /** "Is there room to stand up here?" must test the turned hitbox. */
    @WrapOperation(
        method = "wouldNotSuffocateAtTargetPose",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityDimensions;makeBoundingBox(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/AABB;"
        )
    )
    private AABB gravityflip$turnPoseBox(final EntityDimensions dimensions, final Vec3 feet, final Operation<AABB> original) {
        Direction gravity = Gravity.of((LivingEntity) (Object) this);
        return gravity == Direction.DOWN ? original.call(dimensions, feet) : GravityMath.makeBox(dimensions, feet, gravity);
    }

    @Unique
    private static void gravityflip$setLocal(
        final LivingEntity entity, final double x, final double y, final double z, final Operation<Void> original
    ) {
        Direction gravity = Gravity.of(entity);
        if (gravity == Direction.DOWN) {
            original.call(entity, x, y, z);
            return;
        }
        Vec3 world = GravityMath.toWorld(x, y, z, gravity);
        original.call(entity, world.x, world.y, world.z);
    }
}
