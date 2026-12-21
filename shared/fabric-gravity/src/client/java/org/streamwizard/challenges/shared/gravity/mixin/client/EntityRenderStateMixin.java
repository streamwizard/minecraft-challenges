package org.streamwizard.challenges.shared.gravity.mixin.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.streamwizard.challenges.shared.gravity.client.GravityRenderState;

@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateMixin implements GravityRenderState {

    @Unique
    private final Quaternionf swgravity$rotation = new Quaternionf();

    @Unique
    private final Vector3f swgravity$center = new Vector3f();

    @Unique
    private float swgravity$halfHeight;

    @Override
    public Quaternionf swgravity$rotation() {
        return this.swgravity$rotation;
    }

    @Override
    public Vector3f swgravity$center() {
        return this.swgravity$center;
    }

    @Override
    public float swgravity$halfHeight() {
        return this.swgravity$halfHeight;
    }

    @Override
    public void swgravity$set(final Quaternionf rotation, final Vector3f center, final float halfHeight) {
        this.swgravity$rotation.set(rotation);
        this.swgravity$center.set(center);
        this.swgravity$halfHeight = halfHeight;
    }
}
