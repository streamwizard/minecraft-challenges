package org.streamwizard.challenges.gravityflip.mixin.client;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.streamwizard.challenges.gravityflip.client.GravityTurn;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;

@Mixin(Entity.class)
public abstract class EntityTurnMixin implements GravityTurn {

    @Unique
    private Direction gravityflip$turnTarget;

    @Unique
    private final Quaternionf gravityflip$turnFrom = new Quaternionf();

    @Unique
    private final Quaternionf gravityflip$turnNow = new Quaternionf();

    @Unique
    private long gravityflip$turnStart;

    @Override
    public Quaternionf gravityflip$visualRotation() {
        Direction gravity = Gravity.of((Entity) (Object) this);
        Quaternionf target = GravityMath.localToWorld(gravity);
        long now = System.nanoTime();

        if (this.gravityflip$turnTarget == null) {
            // First time we see this entity: no animation.
            this.gravityflip$turnTarget = gravity;
            this.gravityflip$turnNow.set(target);
            this.gravityflip$turnStart = now - DURATION_NANOS;
        } else if (gravity != this.gravityflip$turnTarget) {
            // Gravity flipped: start turning from wherever we are now (even mid-turn).
            this.gravityflip$turnTarget = gravity;
            this.gravityflip$turnFrom.set(this.gravityflip$turnNow);
            this.gravityflip$turnStart = now;
        }

        float t = Math.min(1.0F, (now - this.gravityflip$turnStart) / (float) DURATION_NANOS);
        if (t >= 1.0F) {
            this.gravityflip$turnNow.set(target);
        } else {
            float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            this.gravityflip$turnNow.set(this.gravityflip$turnFrom).slerp(target, eased);
        }
        return new Quaternionf(this.gravityflip$turnNow);
    }
}
