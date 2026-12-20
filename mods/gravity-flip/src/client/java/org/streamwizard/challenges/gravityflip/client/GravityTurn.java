package org.streamwizard.challenges.gravityflip.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.streamwizard.challenges.gravityflip.gravity.Gravity;
import org.streamwizard.challenges.gravityflip.gravity.GravityMath;

/**
 * Smooth visual turn when gravity flips. Client only, looks only.
 *
 * <p>The game switches gravity in one tick. On screen, the camera and the model swing from
 * the old direction to the new one around the middle of the body, over {@link #DURATION_NANOS}.
 * Added to every entity by EntityTurnMixin.
 */
public interface GravityTurn {

    long DURATION_NANOS = 400_000_000L;

    /** Local-to-world rotation to draw with right now. A new copy. */
    Quaternionf gravityflip$visualRotation();

    static Quaternionf visual(final Entity entity) {
        return ((GravityTurn) entity).gravityflip$visualRotation();
    }

    /**
     * Where the eyes are drawn: the middle of the hitbox, plus the turning "up" times the
     * eye height above the middle. At the start of a turn this is exactly the old eye spot,
     * at the end exactly the new one.
     */
    static Vec3 eyePosition(final Entity entity, final float partialTick, final double eyeHeight) {
        double half = entity.getBbHeight() / 2.0;
        Vec3 center = entity.getPosition(partialTick).add(GravityMath.toWorld(0.0, half, 0.0, Gravity.of(entity)));
        Vector3f up = visual(entity).transform(new Vector3f(0.0F, (float) (eyeHeight - half), 0.0F));
        return center.add(up.x, up.y, up.z);
    }

    static boolean isIdentity(final Quaternionf q) {
        return Math.abs(q.x) < 1.0E-5F && Math.abs(q.y) < 1.0E-5F && Math.abs(q.z) < 1.0E-5F;
    }
}
