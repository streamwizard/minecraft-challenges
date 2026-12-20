package org.streamwizard.challenges.gravityflip.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;
import org.streamwizard.challenges.gravityflip.gravity.LocalSpeed;

/**
 * Falling and jumping along the player's own gravity.
 *
 * <p>Vanilla's air and jump code only touches the speed through a few calls. We turn the
 * speed into local space where it is read and back into world space where it is written,
 * so the vanilla math in between (gravity, air drag, jump power) runs unchanged.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Shadow
    @Final
    public WalkAnimationState walkAnimation;

    @Shadow
    protected abstract void updateWalkAnimation(float distance);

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

    // ---- Ladders -----------------------------------------------------------------------------

    /** Ladder speed limits (slow sideways, slow slide down) along local axes. */
    @WrapOperation(
        method = "handleRelativeFrictionAndCalculateMovement",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;handleOnClimbable(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private Vec3 gravityflip$localClimbLimits(final LivingEntity entity, final Vec3 world, final Operation<Vec3> original) {
        Direction gravity = Gravity.of(entity);
        if (gravity == Direction.DOWN) {
            return original.call(entity, world);
        }
        return GravityMath.toWorld(original.call(entity, GravityMath.toLocal(world, gravity)), gravity);
    }

    /** Walking into a ladder climbs it: local up speed 0.2. */
    @WrapOperation(
        method = "handleRelativeFrictionAndCalculateMovement",
        at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 gravityflip$localClimbUp(
        final double x, final double y, final double z, final Operation<Vec3> original, @Local(name = "movement") final Vec3 movement
    ) {
        Direction gravity = Gravity.of((LivingEntity) (Object) this);
        if (gravity == Direction.DOWN) {
            return original.call(x, y, z);
        }
        Vec3 local = GravityMath.toLocal(movement, gravity);
        return GravityMath.toWorld(original.call(local.x, y, local.z), gravity);
    }

    // ---- Water and lava ----------------------------------------------------------------------
    // Fluid movement reads and writes the speed in many small steps. Instead of patching each,
    // run the whole thing with the speed held in local space (see LocalSpeed).

    @WrapMethod(method = "travelInFluid")
    private void gravityflip$travelInFluidLocal(final Vec3 input, final Operation<Void> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        Direction gravity = Gravity.of(self);
        if (gravity == Direction.DOWN) {
            original.call(input);
            return;
        }
        LocalSpeed flag = (LocalSpeed) self;
        self.setDeltaMovement(GravityMath.toLocal(self.getDeltaMovement(), gravity));
        flag.gravityflip$setLocalSpeed(true);
        try {
            original.call(input);
        } finally {
            flag.gravityflip$setLocalSpeed(false);
            self.setDeltaMovement(GravityMath.toWorld(self.getDeltaMovement(), gravity));
        }
    }

    /** move() needs world space: switch the speed to world for the call, then back. */
    @WrapOperation(
        method = {"travelInWater", "travelInLava"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V")
    )
    private void gravityflip$moveInWorldSpace(
        final LivingEntity entity, final MoverType type, final Vec3 delta, final Operation<Void> original
    ) {
        LocalSpeed flag = (LocalSpeed) entity;
        if (!flag.gravityflip$isLocalSpeed()) {
            original.call(entity, type, delta);
            return;
        }
        Direction gravity = Gravity.of(entity);
        flag.gravityflip$setLocalSpeed(false);
        entity.setDeltaMovement(GravityMath.toWorld(entity.getDeltaMovement(), gravity));
        try {
            original.call(entity, type, GravityMath.toWorld(delta, gravity));
        } finally {
            entity.setDeltaMovement(GravityMath.toLocal(entity.getDeltaMovement(), gravity));
            flag.gravityflip$setLocalSpeed(true);
        }
    }

    /** Swimming up (jump) and down (sneak) along local up. */
    @WrapOperation(
        method = {"goDownInWater", "jumpInLiquid"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addDeltaMovement(DDD)V")
    )
    private void gravityflip$swimLocal(
        final LivingEntity entity, final double x, final double y, final double z, final Operation<Void> original
    ) {
        Direction gravity = Gravity.of(entity);
        if (gravity == Direction.DOWN || ((LocalSpeed) entity).gravityflip$isLocalSpeed()) {
            original.call(entity, x, y, z);
            return;
        }
        Vec3 world = GravityMath.toWorld(x, y, z, gravity);
        original.call(entity, world.x, world.y, world.z);
    }

    // ---- Body facing -------------------------------------------------------------------------
    // The body turns toward where you walk. Measure "where" along your own floor.

    @ModifyVariable(method = "tick", at = @At("STORE"), name = "xd")
    private double gravityflip$localWalkX(final double worldX) {
        return gravityflip$localWalk(worldX, true);
    }

    @ModifyVariable(method = "tick", at = @At("STORE"), name = "zd")
    private double gravityflip$localWalkZ(final double worldZ) {
        return gravityflip$localWalk(worldZ, false);
    }

    @Unique
    private double gravityflip$localWalk(final double world, final boolean x) {
        LivingEntity self = (LivingEntity) (Object) this;
        Direction gravity = Gravity.of(self);
        if (gravity == Direction.DOWN) {
            return world;
        }
        Vec3 local = GravityMath.toLocal(self.getX() - self.xo, self.getY() - self.yo, self.getZ() - self.zo, gravity);
        return x ? local.x : local.z;
    }

    // ---- Walk animation ----------------------------------------------------------------------

    /** Legs swing for walking along your own floor, not for falling sideways. */
    @Inject(method = "calculateEntityAnimation", at = @At("HEAD"), cancellable = true)
    private void gravityflip$localWalkAnimation(final boolean useY, final CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        Direction gravity = Gravity.of(self);
        if (gravity == Direction.DOWN) {
            return;
        }
        ci.cancel();
        Vec3 local = GravityMath.toLocal(self.getX() - self.xo, self.getY() - self.yo, self.getZ() - self.zo, gravity);
        float distance = (float) Mth.length(local.x, useY ? local.y : 0.0, local.z);
        if (!self.isPassenger() && self.isAlive()) {
            updateWalkAnimation(distance);
        } else {
            this.walkAnimation.stop();
        }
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
