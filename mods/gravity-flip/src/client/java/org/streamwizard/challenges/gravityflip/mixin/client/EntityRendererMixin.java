package org.streamwizard.challenges.gravityflip.mixin.client;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.streamwizard.challenges.gravityflip.client.GravityRenderState;
import org.streamwizard.challenges.gravityflip.client.GravityTurn;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;

/** Copies each entity's gravity into its render state, so drawing can turn the model. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void gravityflip$extractGravity(final Entity entity, final EntityRenderState state, final float partialTicks, final CallbackInfo ci) {
        float half = entity.getBbHeight() / 2.0F;
        Vec3 center = GravityMath.toWorld(0.0, half, 0.0, Gravity.of(entity));
        ((GravityRenderState) state).gravityflip$set(
            GravityTurn.visual(entity), new Vector3f((float) center.x, (float) center.y, (float) center.z), half
        );
    }
}
