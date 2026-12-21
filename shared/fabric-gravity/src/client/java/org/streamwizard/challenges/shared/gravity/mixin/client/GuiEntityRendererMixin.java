package org.streamwizard.challenges.shared.gravity.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.streamwizard.challenges.shared.gravity.client.GravityRenderState;

/** The player in the inventory screen always stands upright. */
@Mixin(GuiEntityRenderer.class)
public abstract class GuiEntityRendererMixin {

    @WrapOperation(
        method = "renderToTexture",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"
        )
    )
    private void swgravity$uprightInGui(
        final EntityRenderDispatcher dispatcher, final EntityRenderState state, final CameraRenderState camera,
        final double x, final double y, final double z, final PoseStack poseStack, final SubmitNodeCollector collector,
        final Operation<Void> original
    ) {
        ((GravityRenderState) state).swgravity$set(new Quaternionf(), new Vector3f(), 0.0F);
        original.call(dispatcher, state, camera, x, y, z, poseStack, collector);
    }
}
