package org.streamwizard.challenges.shared.gravity.mixin.client;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.streamwizard.challenges.shared.gravity.client.GravityTurn;
import org.streamwizard.challenges.shared.gravity.Gravity;
import org.streamwizard.challenges.shared.gravity.GravityMath;

@Mixin(Entity.class)
public abstract class EntityTurnMixin implements GravityTurn {

    @Unique
    private Direction swgravity$turnTarget;

    @Unique
    private final Quaternionf swgravity$turnFrom = new Quaternionf();

    @Unique
    private final Quaternionf swgravity$turnNow = new Quaternionf();

    @Unique
    private long swgravity$turnStart;

    @Override
    public Quaternionf swgravity$visualRotation() {
        Direction gravity = Gravity.of((Entity) (Object) this);
        Quaternionf target = GravityMath.localToWorld(gravity);
        long now = System.nanoTime();

        if (this.swgravity$turnTarget == null) {
            // First time we see this entity: no animation.
            this.swgravity$turnTarget = gravity;
            this.swgravity$turnNow.set(target);
            this.swgravity$turnStart = now - DURATION_NANOS;
        } else if (gravity != this.swgravity$turnTarget) {
            // Gravity flipped: start turning from wherever we are now (even mid-turn).
            this.swgravity$turnTarget = gravity;
            this.swgravity$turnFrom.set(this.swgravity$turnNow);
            this.swgravity$turnStart = now;
        }

        float t = Math.min(1.0F, (now - this.swgravity$turnStart) / (float) DURATION_NANOS);
        if (t >= 1.0F) {
            this.swgravity$turnNow.set(target);
        } else {
            float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            this.swgravity$turnNow.set(this.swgravity$turnFrom).slerp(target, eased);
        }
        return new Quaternionf(this.swgravity$turnNow);
    }
}
