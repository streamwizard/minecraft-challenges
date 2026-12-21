package org.streamwizard.challenges.shared.gravity.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.streamwizard.challenges.shared.gravity.client.GravityRenderState;
import org.streamwizard.challenges.shared.gravity.client.GravityTurn;

/**
 * Turns the whole model around its feet to match gravity. The model is built in local
 * space (feet at 0, head up +Y), so one rotation puts it on the right wall.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(
        method = "submit",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V", ordinal = 0, shift = At.Shift.AFTER)
    )
    private void swgravity$turnModel(
        final EntityRenderState state, final CameraRenderState camera, final double x, final double y, final double z,
        final PoseStack poseStack, final SubmitNodeCollector collector, final CallbackInfo ci
    ) {
        GravityRenderState turn = (GravityRenderState) state;
        Quaternionf rotation = turn.swgravity$rotation();
        if (GravityTurn.isIdentity(rotation)) {
            return;
        }
        // Turn around the middle of the body, not the feet, so mid-turn it doesn't swing wide.
        Vector3f center = turn.swgravity$center();
        poseStack.translate(center.x, center.y, center.z);
        poseStack.rotate(rotation);
        poseStack.translate(0.0F, -turn.swgravity$halfHeight(), 0.0F);
    }
}
