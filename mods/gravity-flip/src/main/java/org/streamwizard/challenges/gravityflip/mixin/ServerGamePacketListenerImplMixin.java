package org.streamwizard.challenges.gravityflip.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;

/** The server's movement checks, taught that "up" can point any way. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    /** Used to spot jumps and to reset fall distance. */
    @ModifyVariable(method = "handlePlayerPositionChange", at = @At("STORE"), name = "movedUpwards")
    private boolean gravityflip$movedLocalUp(
        final boolean movedUpwards,
        @Local(name = "xDist") final double xDist,
        @Local(name = "yDist") final double yDist,
        @Local(name = "zDist") final double zDist
    ) {
        Direction gravity = Gravity.of(this.player);
        if (gravity == Direction.DOWN) {
            return movedUpwards;
        }
        return GravityMath.toLocal(xDist, yDist, zDist, gravity).y > 0.0;
    }

    /**
     * "Moved wrongly" check. Vanilla ignores the up/down error (players step and jump), but
     * only along world Y. Ignore it along the player's own up instead.
     */
    @ModifyVariable(method = "handlePlayerPositionChange", at = @At(value = "STORE", ordinal = 1), name = "movedDist")
    private double gravityflip$localMoveError(
        final double movedDist,
        @Local(name = "targetX") final double targetX,
        @Local(name = "targetY") final double targetY,
        @Local(name = "targetZ") final double targetZ
    ) {
        Direction gravity = Gravity.of(this.player);
        if (gravity == Direction.DOWN) {
            return movedDist;
        }
        Vec3 error = GravityMath.toLocal(
            targetX - this.player.getX(), targetY - this.player.getY(), targetZ - this.player.getZ(), gravity
        );
        return error.x * error.x + error.z * error.z;
    }

    // ---- Flying kick -------------------------------------------------------------------------
    // The server kicks you for "flying" when you float with only air under your feet.
    // Both checks below look along world down; make them look along the player's gravity.

    /** "Is there only air under you?" looks 0.55 blocks past your feet, toward gravity. */
    @WrapOperation(
        method = "noBlocksAround",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;expandTowards(DDD)Lnet/minecraft/world/phys/AABB;")
    )
    private AABB gravityflip$lookUnderLocalFeet(
        final AABB box, final double x, final double y, final double z, final Operation<AABB> original, final Entity entity
    ) {
        Direction gravity = Gravity.of(entity);
        if (gravity == Direction.DOWN) {
            return original.call(box, x, y, z);
        }
        Vec3 world = GravityMath.toWorld(x, y, z, gravity);
        return original.call(box, world.x, world.y, world.z);
    }

    /** "Are you falling?" means moving toward your gravity, not toward world down. */
    @ModifyVariable(method = "handlePlayerPositionChange", at = @At("STORE"), name = "oyDist")
    private double gravityflip$localFallDistance(
        final double oyDist,
        @Local(name = "xDist") final double xDist,
        @Local(name = "zDist") final double zDist
    ) {
        Direction gravity = Gravity.of(this.player);
        if (gravity == Direction.DOWN) {
            return oyDist;
        }
        return GravityMath.toLocal(xDist, oyDist, zDist, gravity).y;
    }
}
