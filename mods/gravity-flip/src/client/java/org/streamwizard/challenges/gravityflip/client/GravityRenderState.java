package org.streamwizard.challenges.gravityflip.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Added to every EntityRenderState: how to turn the model while drawing it. */
public interface GravityRenderState {

    /** Local-to-world rotation, mid-turn included. */
    Quaternionf gravityflip$rotation();

    /** Middle of the hitbox, seen from the feet. The model turns around this point. */
    Vector3f gravityflip$center();

    /** Half the hitbox height. */
    float gravityflip$halfHeight();

    void gravityflip$set(Quaternionf rotation, Vector3f center, float halfHeight);
}
