package org.streamwizard.challenges.gravityflip.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;

/** Sneaking at edges and creative flying, along the player's own gravity. */
@Mixin(Player.class)
public abstract class PlayerMixin {

    /** Local up speed before travel(), for creative flying. */
    @Unique
    private double gravityflip$flyUpSpeed;

    // ---- Sneaking at edges -------------------------------------------------------------------

    /** Run vanilla's edge check on the local move, then turn the result back. */
    @WrapMethod(method = "maybeBackOffFromEdge")
    private Vec3 gravityflip$localEdge(final Vec3 delta, final MoverType type, final Operation<Vec3> original) {
        Direction gravity = Gravity.of((Player) (Object) this);
        if (gravity == Direction.DOWN) {
            return original.call(delta, type);
        }
        return GravityMath.toWorld(original.call(GravityMath.toLocal(delta, gravity), type), gravity);
    }

    /** "Would I fall here?": test a thin slice under the local feet, shifted by a local x/z move. */
    @Inject(method = "canFallAtLeast", at = @At("HEAD"), cancellable = true)
    private void gravityflip$localCanFall(
        final double deltaX, final double deltaZ, final double minHeight, final CallbackInfoReturnable<Boolean> cir
    ) {
        Player self = (Player) (Object) this;
        Direction gravity = Gravity.of(self);
        if (gravity == Direction.DOWN) {
            return;
        }
        AABB box = GravityMath.toLocal(self.getBoundingBox(), gravity);
        AABB below = new AABB(
            box.minX + 1.0E-7 + deltaX, box.minY - minHeight - 1.0E-7, box.minZ + 1.0E-7 + deltaZ,
            box.maxX - 1.0E-7 + deltaX, box.minY, box.maxZ - 1.0E-7 + deltaZ
        );
        cir.setReturnValue(self.level().noCollision(self, GravityMath.toWorld(below, gravity)));
    }

    // ---- Creative flying ---------------------------------------------------------------------

    @Inject(method = "travel", at = @At("HEAD"))
    private void gravityflip$rememberFlyUpSpeed(final Vec3 input, final CallbackInfo ci) {
        Player self = (Player) (Object) this;
        this.gravityflip$flyUpSpeed = GravityMath.toLocal(self.getDeltaMovement(), Gravity.of(self)).y;
    }

    /** Flying slows your up/down speed each tick: do that along local up. */
    @WrapOperation(
        method = "travel",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;with(Lnet/minecraft/core/Direction$Axis;D)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 gravityflip$localFlyDamping(final Vec3 speed, final Direction.Axis axis, final double value, final Operation<Vec3> original) {
        Direction gravity = Gravity.of((Player) (Object) this);
        if (gravity == Direction.DOWN) {
            return original.call(speed, axis, value);
        }
        Vec3 local = GravityMath.toLocal(speed, gravity);
        return GravityMath.toWorld(local.x, this.gravityflip$flyUpSpeed * 0.6, local.z, gravity);
    }

    // ---- Standing, crouching, crawling -------------------------------------------------------

    /** "Do I fit standing up here?" must test the turned hitbox, or you crawl under every tree. */
    @WrapOperation(
        method = "canPlayerFitWithinBlocksAndEntitiesWhen",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityDimensions;makeBoundingBox(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/AABB;"
        )
    )
    private AABB gravityflip$turnPoseFitBox(final EntityDimensions dimensions, final Vec3 feet, final Operation<AABB> original) {
        Direction gravity = Gravity.of((Player) (Object) this);
        return gravity == Direction.DOWN ? original.call(dimensions, feet) : GravityMath.makeBox(dimensions, feet, gravity);
    }
}
