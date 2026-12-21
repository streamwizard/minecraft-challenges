package org.streamwizard.challenges.shared.gravity.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Added to every EntityRenderState: how to turn the model while drawing it. */
public interface GravityRenderState {

    /** Local-to-world rotation, mid-turn included. */
    Quaternionf swgravity$rotation();

    /** Middle of the hitbox, seen from the feet. The model turns around this point. */
    Vector3f swgravity$center();

    /** Half the hitbox height. */
    float swgravity$halfHeight();

    void swgravity$set(Quaternionf rotation, Vector3f center, float halfHeight);
}
