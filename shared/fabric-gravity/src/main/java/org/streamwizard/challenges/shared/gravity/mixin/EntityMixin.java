package org.streamwizard.challenges.shared.gravity.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.floats.FloatArraySet;
import it.unimi.dsi.fastutil.floats.FloatArrays;
import it.unimi.dsi.fastutil.floats.FloatSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.streamwizard.challenges.shared.gravity.Gravity;
import org.streamwizard.challenges.shared.gravity.GravityMath;
import org.streamwizard.challenges.shared.gravity.LocalSpeed;

/**
 * Core of turned gravity: hitbox, eyes, looking, walking, colliding, landing and fall damage.
 *
 * <p>The trick everywhere: turn the world vector into the player's local space, run the
 * normal Minecraft rule there (where "down" is -Y again), turn the result back.
 * Every patch does nothing when gravity points down.
 */
@Mixin(Entity.class)
public abstract class EntityMixin implements LocalSpeed {

    @Unique
    private static final double SUPPORT_EPSILON = 1.0E-3;

    @Shadow
    private EntityDimensions dimensions;

    @Shadow
    private float eyeHeight;

    @Shadow
    public Optional<BlockPos> mainSupportingBlockPos;

    @Shadow
    private boolean onGroundNoBlocks;

    @Shadow
    protected abstract void onBelowWorld();

    /**
     * The void above: with gravity up, 64 blocks over the build limit hurts like 64 blocks under
     * the world. Without it you fall into the sky forever.
     */
    @Inject(method = "checkBelowWorld", at = @At("HEAD"))
    private void swgravity$voidAbove(final CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (Gravity.of(self) == Direction.UP && self.getY() > self.level().getMaxY() + 64) {
            this.onBelowWorld();
        }
    }

    /** The movement asked for in the current move() call, before collision cut it short. */
    @Unique
    private Vec3 swgravity$wantedMove = Vec3.ZERO;

    /** Gravity the current hitbox was built for. When it changes, the box is rebuilt. */
    @Unique
    private Direction swgravity$boxGravity = Direction.DOWN;

    /** See {@link LocalSpeed}. */
    @Unique
    private boolean swgravity$localSpeed;

    @Override
    public boolean swgravity$isLocalSpeed() {
        return this.swgravity$localSpeed;
    }

    @Override
    public void swgravity$setLocalSpeed(final boolean localSpeed) {
        this.swgravity$localSpeed = localSpeed;
    }

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract void setBoundingBox(AABB box);

    @Shadow
    public abstract boolean onGround();

    @Shadow
    public abstract float maxUpStep();

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract Vec3 position();

    @Unique
    private Entity swgravity$self() {
        return (Entity) (Object) this;
    }

    // ---- Hitbox ------------------------------------------------------------------------------

    @Inject(method = "makeBoundingBox(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/AABB;", at = @At("HEAD"), cancellable = true)
    private void swgravity$turnBoundingBox(final Vec3 position, final CallbackInfoReturnable<AABB> cir) {
        Direction gravity = Gravity.of(swgravity$self());
        if (gravity != Direction.DOWN) {
            cir.setReturnValue(GravityMath.makeBox(this.dimensions, position, gravity));
        }
    }

    /** Gravity syncs separately from position, so rebuild the box as soon as it changes. */
    @Inject(method = "baseTick", at = @At("HEAD"))
    private void swgravity$rebuildBoxOnGravityChange(final CallbackInfo ci) {
        Direction gravity = Gravity.of(swgravity$self());
        if (gravity != this.swgravity$boxGravity) {
            this.swgravity$boxGravity = gravity;
            setBoundingBox(GravityMath.makeBox(this.dimensions, position(), gravity));
        }
    }

    // ---- Eyes and looking --------------------------------------------------------------------
    // yRot and xRot stay in local space: the mouse turns you relative to your own floor.

    @ModifyReturnValue(
        method = {
            "getViewVector(F)Lnet/minecraft/world/phys/Vec3;",
            "getUpVector(F)Lnet/minecraft/world/phys/Vec3;",
            "getLookAngle()Lnet/minecraft/world/phys/Vec3;"
        },
        at = @At("RETURN")
    )
    private Vec3 swgravity$turnLook(final Vec3 local) {
        Direction gravity = Gravity.of(swgravity$self());
        return gravity == Direction.DOWN ? local : GravityMath.toWorld(local, gravity);
    }

    @Inject(method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private void swgravity$turnEyePosition(final CallbackInfoReturnable<Vec3> cir) {
        Direction gravity = Gravity.of(swgravity$self());
        if (gravity != Direction.DOWN) {
            cir.setReturnValue(position().add(GravityMath.toWorld(0.0, this.eyeHeight, 0.0, gravity)));
        }
    }

    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private void swgravity$turnEyePosition(final float partialTick, final CallbackInfoReturnable<Vec3> cir) {
        Entity self = swgravity$self();
        Direction gravity = Gravity.of(self);
        if (gravity != Direction.DOWN) {
            cir.setReturnValue(self.getPosition(partialTick).add(GravityMath.toWorld(0.0, this.eyeHeight, 0.0, gravity)));
        }
    }

    @Inject(method = "getEyeY", at = @At("HEAD"), cancellable = true)
    private void swgravity$turnEyeY(final CallbackInfoReturnable<Double> cir) {
        Direction gravity = Gravity.of(swgravity$self());
        if (gravity != Direction.DOWN) {
            cir.setReturnValue(position().y + GravityMath.toWorld(0.0, this.eyeHeight, 0.0, gravity).y);
        }
    }

    /** Suffocating checks a thin slice at eye height, flat to the player's own floor. */
    @Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
    private void swgravity$localInWall(final CallbackInfoReturnable<Boolean> cir) {
        Entity self = swgravity$self();
        Direction gravity = Gravity.of(self);
        if (gravity == Direction.DOWN) {
            return;
        }
        if (self.noPhysics) {
            cir.setReturnValue(false);
            return;
        }
        double half = this.dimensions.width() * 0.8 / 2.0;
        AABB eyes = GravityMath.toWorld(new AABB(-half, -5.0E-7, -half, half, 5.0E-7, half), gravity).move(self.getEyePosition());
        Level level = level();
        cir.setReturnValue(BlockPos.betweenClosedStream(eyes).anyMatch(pos -> {
            BlockState state = level.getBlockState(pos);
            return !state.isAir()
                && state.isSuffocating(level, pos)
                && Shapes.joinIsNotEmpty(state.getCollisionShape(level, pos).move(pos), Shapes.create(eyes), BooleanOp.AND);
        }));
    }

    // ---- Walking -----------------------------------------------------------------------------

    /** WASD input is built in local space (yRot is local), so turn it into the world. */
    @ModifyArg(
        method = "moveRelative",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;addDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V")
    )
    private Vec3 swgravity$turnWalkInput(final Vec3 local) {
        Direction gravity = Gravity.of(swgravity$self());
        if (gravity == Direction.DOWN || this.swgravity$localSpeed) {
            return local;
        }
        return GravityMath.toWorld(local, gravity);
    }

    // ---- Collision ---------------------------------------------------------------------------

    @Inject(method = "collide", at = @At("HEAD"), cancellable = true)
    private void swgravity$collideInLocalSpace(final Vec3 movement, final CallbackInfoReturnable<Vec3> cir) {
        Entity self = swgravity$self();
        Direction gravity = Gravity.of(self);
        if (gravity == Direction.DOWN || movement.lengthSqr() == 0.0) {
            return;
        }

        AABB box = getBoundingBox();
        Level level = level();
        Vec3 local = GravityMath.toLocal(movement, gravity);
        List<VoxelShape> colliders = Entity.collectAllColliders(self, level, box.expandTowards(movement));
        Vec3 step = swgravity$collideLocal(local, box, colliders, gravity);

        boolean xHit = local.x != step.x;
        boolean yHit = local.y != step.y;
        boolean zHit = local.z != step.z;
        boolean landed = yHit && local.y < 0.0;

        // Step up onto slabs and stairs, same rule as vanilla but along the player's own up.
        if (maxUpStep() > 0.0F && (landed || onGround()) && (xHit || zHit)) {
            AABB grounded = landed ? box.move(GravityMath.toWorld(0.0, step.y, 0.0, gravity)) : box;
            AABB stepArea = grounded.expandTowards(GravityMath.toWorld(local.x, maxUpStep(), local.z, gravity));
            if (!landed) {
                stepArea = stepArea.expandTowards(GravityMath.toWorld(0.0, -1.0E-5, 0.0, gravity));
            }

            List<VoxelShape> stepColliders = Entity.collectAllColliders(self, level, stepArea);
            for (float height : swgravity$stepHeights(grounded, stepColliders, maxUpStep(), (float) step.y, gravity)) {
                Vec3 stepped = swgravity$collideLocal(new Vec3(local.x, height, local.z), grounded, stepColliders, gravity);
                if (stepped.horizontalDistanceSqr() > step.horizontalDistanceSqr()) {
                    double toGround = GravityMath.toLocal(box, gravity).minY - GravityMath.toLocal(grounded, gravity).minY;
                    cir.setReturnValue(GravityMath.toWorld(stepped.subtract(0.0, toGround, 0.0), gravity));
                    return;
                }
            }
        }

        cir.setReturnValue(GravityMath.toWorld(step, gravity));
    }

    /** Vanilla collision order (up/down first, then the larger sideways axis last), in local space. */
    @Unique
    private static Vec3 swgravity$collideLocal(final Vec3 local, final AABB box, final List<VoxelShape> colliders, final Direction gravity) {
        if (colliders.isEmpty()) {
            return local;
        }

        AABB moved = box;
        double y = swgravity$collideAxis(Direction.UP, local.y, moved, colliders, gravity);
        moved = moved.move(GravityMath.toWorld(0.0, y, 0.0, gravity));

        double x = local.x;
        double z = local.z;
        boolean zFirst = Math.abs(x) < Math.abs(z);
        if (zFirst) {
            z = swgravity$collideAxis(Direction.SOUTH, z, moved, colliders, gravity);
            moved = moved.move(GravityMath.toWorld(0.0, 0.0, z, gravity));
        }
        x = swgravity$collideAxis(Direction.EAST, x, moved, colliders, gravity);
        if (!zFirst) {
            moved = moved.move(GravityMath.toWorld(x, 0.0, 0.0, gravity));
            z = swgravity$collideAxis(Direction.SOUTH, z, moved, colliders, gravity);
        }
        return new Vec3(x, y, z);
    }

    /** How far the box can move along one local axis. {@code localAxis} is that axis' positive side. */
    @Unique
    private static double swgravity$collideAxis(
        final Direction localAxis, final double amount, final AABB box, final List<VoxelShape> colliders, final Direction gravity
    ) {
        if (amount == 0.0) {
            return 0.0;
        }
        Direction world = GravityMath.toWorld(localAxis, gravity);
        int sign = world.getAxisDirection().getStep();
        double moved = Shapes.collide(world.getAxis(), box, colliders, amount * sign) * sign;
        return Math.abs(moved) < 1.0E-7 ? 0.0 : moved;
    }

    @Unique
    private static float[] swgravity$stepHeights(
        final AABB box, final List<VoxelShape> colliders, final float maxStep, final float skip, final Direction gravity
    ) {
        Direction up = GravityMath.toWorld(Direction.UP, gravity);
        int sign = up.getAxisDirection().getStep();
        double floor = GravityMath.toLocal(box, gravity).minY;
        FloatSet heights = new FloatArraySet(4);
        for (VoxelShape collider : colliders) {
            for (double coord : collider.getCoords(up.getAxis())) {
                float height = (float) (coord * sign - floor);
                if (height >= 0.0F && height != skip && height <= maxStep) {
                    heights.add(height);
                }
            }
        }
        float[] sorted = heights.toFloatArray();
        FloatArrays.unstableSort(sorted);
        return sorted;
    }

    // ---- move(): ground, bumps and speed in local space --------------------------------------

    @WrapOperation(
        method = "move",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 swgravity$rememberWantedMove(final Entity entity, final Vec3 movement, final Operation<Vec3> original) {
        this.swgravity$wantedMove = movement;
        return original.call(entity, movement);
    }

    /** "Did we move up or down?" means along the player's own up. */
    @Redirect(method = "move", at = @At(value = "INVOKE", target = "Ljava/lang/Math;abs(D)D", ordinal = 0))
    private double swgravity$localVerticalMove(final double worldY) {
        Direction gravity = Gravity.of(swgravity$self());
        if (gravity == Direction.DOWN) {
            return Math.abs(worldY);
        }
        return Math.abs(GravityMath.toLocal(this.swgravity$wantedMove, gravity).y);
    }

    @WrapOperation(
        method = "move",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setOnGroundWithMovement(ZZLnet/minecraft/world/phys/Vec3;)V")
    )
    private void swgravity$localGround(
        final Entity entity, final boolean onGround, final boolean horizontalCollision, final Vec3 movement, final Operation<Void> original
    ) {
        Direction gravity = Gravity.of(entity);
        if (gravity == Direction.DOWN) {
            original.call(entity, onGround, horizontalCollision, movement);
            return;
        }

        Vec3 wanted = GravityMath.toLocal(this.swgravity$wantedMove, gravity);
        Vec3 got = GravityMath.toLocal(movement, gravity);
        boolean vertical = !Mth.equal(wanted.y, got.y);
        boolean landed = vertical && wanted.y < 0.0;
        boolean sideways = !Mth.equal(wanted.x, got.x) || !Mth.equal(wanted.z, got.z);
        entity.verticalCollision = vertical;
        entity.verticalCollisionBelow = landed;
        original.call(entity, landed, sideways, movement);
    }

    /** After bumping into something, stop moving along the local axes that hit. */
    @WrapOperation(
        method = "move",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;restituteMovementAfterCollisions(Lnet/minecraft/world/level/block/state/BlockState;ZZLnet/minecraft/world/phys/Vec3;)V"
        )
    )
    private void swgravity$localBump(
        final Entity entity, final BlockState state, final boolean xHit, final boolean zHit, final Vec3 movement, final Operation<Void> original
    ) {
        Direction gravity = Gravity.of(entity);
        if (gravity == Direction.DOWN) {
            original.call(entity, state, xHit, zHit, movement);
            return;
        }

        Vec3 wanted = GravityMath.toLocal(this.swgravity$wantedMove, gravity);
        Vec3 got = GravityMath.toLocal(movement, gravity);
        Vec3 speed = GravityMath.toLocal(entity.getDeltaMovement(), gravity);
        entity.setDeltaMovement(GravityMath.toWorld(
            Mth.equal(wanted.x, got.x) ? speed.x : 0.0,
            Mth.equal(wanted.y, got.y) ? speed.y : 0.0,
            Mth.equal(wanted.z, got.z) ? speed.z : 0.0,
            gravity
        ));
    }

    /** Soul sand and honey slow you sideways, not up and down. */
    @WrapOperation(
        method = "move",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;multiply(DDD)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 swgravity$localBlockSpeed(
        final Vec3 speed, final double x, final double y, final double z, final Operation<Vec3> original
    ) {
        Direction gravity = Gravity.of(swgravity$self());
        if (gravity == Direction.DOWN) {
            return original.call(speed, x, y, z);
        }
        Vec3 local = GravityMath.toLocal(speed, gravity);
        return GravityMath.toWorld(local.x * x, local.y * y, local.z * z, gravity);
    }

    // ---- Standing on blocks ------------------------------------------------------------------

    @Inject(method = "checkSupportingBlock", at = @At("HEAD"), cancellable = true)
    private void swgravity$localSupportingBlock(final boolean onGround, final Vec3 movement, final CallbackInfo ci) {
        Entity self = swgravity$self();
        Direction gravity = Gravity.of(self);
        if (gravity == Direction.DOWN) {
            return;
        }
        ci.cancel();

        if (!onGround) {
            this.onGroundNoBlocks = false;
            this.mainSupportingBlockPos = Optional.empty();
            return;
        }

        AABB feet = swgravity$feetArea(getBoundingBox(), gravity);
        Optional<BlockPos> support = level().findSupportingBlock(self, feet);
        if (support.isPresent() || this.onGroundNoBlocks) {
            this.mainSupportingBlockPos = support;
        } else if (movement != null) {
            Vec3 local = GravityMath.toLocal(movement, gravity);
            Vec3 back = GravityMath.toWorld(-local.x, 0.0, -local.z, gravity);
            support = level().findSupportingBlock(self, feet.move(back));
            this.mainSupportingBlockPos = support;
        }
        this.onGroundNoBlocks = support.isEmpty();
    }

    /** A thin slice just past the player's feet, on the gravity side of the box. */
    @Unique
    private static AABB swgravity$feetArea(final AABB box, final Direction gravity) {
        double e = SUPPORT_EPSILON;
        return switch (gravity) {
            case DOWN -> new AABB(box.minX, box.minY - e, box.minZ, box.maxX, box.minY, box.maxZ);
            case UP -> new AABB(box.minX, box.maxY, box.minZ, box.maxX, box.maxY + e, box.maxZ);
            case NORTH -> new AABB(box.minX, box.minY, box.minZ - e, box.maxX, box.maxY, box.minZ);
            case SOUTH -> new AABB(box.minX, box.minY, box.maxZ, box.maxX, box.maxY, box.maxZ + e);
            case WEST -> new AABB(box.minX - e, box.minY, box.minZ, box.minX, box.maxY, box.maxZ);
            case EAST -> new AABB(box.maxX, box.minY, box.minZ, box.maxX + e, box.maxY, box.maxZ);
        };
    }

    @Inject(method = "getOnPos(F)Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true)
    private void swgravity$localOnPos(final float offset, final CallbackInfoReturnable<BlockPos> cir) {
        Direction gravity = Gravity.of(swgravity$self());
        if (gravity == Direction.DOWN) {
            return;
        }
        if (this.mainSupportingBlockPos.isPresent()) {
            cir.setReturnValue(this.mainSupportingBlockPos.get());
            return;
        }
        Vec3 probe = position().add(gravity.getStepX() * offset, gravity.getStepY() * offset, gravity.getStepZ() * offset);
        cir.setReturnValue(BlockPos.containing(probe));
    }

    // ---- Fall damage: count falling along gravity, not world down ----------------------------

    @WrapOperation(
        method = "applyEffectsFromBlocks(Ljava/util/List;Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;updateFallDistanceAndCheckFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V"
        )
    )
    private void swgravity$localFallFromBlocks(
        final Entity entity, final double worldY, final boolean onGround, final BlockState state, final BlockPos pos,
        final Operation<Void> original, final List<?> movements, final boolean accumulate
    ) {
        Direction gravity = Gravity.of(entity);
        if (gravity == Direction.DOWN) {
            original.call(entity, worldY, onGround, state, pos);
            return;
        }
        Vec3 total = Vec3.ZERO;
        for (Object part : movements) {
            EntityMovementAccessor movement = (EntityMovementAccessor) part;
            total = total.add(movement.swgravity$to().subtract(movement.swgravity$from()));
        }
        original.call(entity, GravityMath.toLocal(total, gravity).y, onGround, state, pos);
    }

    @WrapOperation(
        method = "updateFallDistanceAndCheckFallDamageForClientControlledEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;updateFallDistanceAndCheckFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V"
        )
    )
    private void swgravity$localFallFromClient(
        final Entity entity, final double worldY, final boolean onGround, final BlockState state, final BlockPos pos,
        final Operation<Void> original, final Vec3 movement, final boolean clientOnGround
    ) {
        Direction gravity = Gravity.of(entity);
        double y = gravity == Direction.DOWN ? worldY : GravityMath.toLocal(movement, gravity).y;
        original.call(entity, y, onGround, state, pos);
    }
}
