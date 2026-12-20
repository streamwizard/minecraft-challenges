package org.streamwizard.challenges.gravityflip.mixin.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.streamwizard.challenges.gravityflip.client.GravityRenderState;

@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateMixin implements GravityRenderState {

    @Unique
    private final Quaternionf gravityflip$rotation = new Quaternionf();

    @Unique
    private final Vector3f gravityflip$center = new Vector3f();

    @Unique
    private float gravityflip$halfHeight;

    @Override
    public Quaternionf gravityflip$rotation() {
        return this.gravityflip$rotation;
    }

    @Override
    public Vector3f gravityflip$center() {
        return this.gravityflip$center;
    }

    @Override
    public float gravityflip$halfHeight() {
        return this.gravityflip$halfHeight;
    }

    @Override
    public void gravityflip$set(final Quaternionf rotation, final Vector3f center, final float halfHeight) {
        this.gravityflip$rotation.set(rotation);
        this.gravityflip$center.set(center);
        this.gravityflip$halfHeight = halfHeight;
    }
}
