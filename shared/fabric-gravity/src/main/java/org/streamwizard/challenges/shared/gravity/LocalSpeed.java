package org.streamwizard.challenges.shared.gravity;

/**
 * Added to every entity by EntityMixin.
 *
 * <p>While "local speed" is on, the entity's delta movement holds a local-space vector
 * instead of a world one. Vanilla code that only does math on the speed (water and lava
 * movement) can then run unchanged. Calls that really need world space, like
 * {@code move()}, convert at the edge.
 */
public interface LocalSpeed {

    boolean swgravity$isLocalSpeed();

    void swgravity$setLocalSpeed(boolean localSpeed);
}
