package org.streamwizard.challenges.gravityflip.gravity;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.streamwizard.challenges.gravityflip.GravityFlip;

/**
 * Which way gravity pulls each player.
 *
 * <p>Stored as a Fabric attachment: saved with the player, synced to every client that can
 * see them, and cleared on death (no copyOnDeath), so you respawn with normal gravity.
 * Only players have gravity. Every other entity always falls down.
 */
public final class Gravity {

    public static final AttachmentType<Direction> DIRECTION = AttachmentRegistry.<Direction>create(
        Identifier.fromNamespaceAndPath(GravityFlip.MOD_ID, "gravity"),
        builder -> builder
            .persistent(Direction.CODEC)
            .syncWith(Direction.STREAM_CODEC, AttachmentSyncPredicate.all())
    );

    private Gravity() {
    }

    /** Loads the class, so the attachment is registered during mod init. */
    public static void init() {
    }

    public static Direction of(final Entity entity) {
        if (entity instanceof Player player) {
            return player.getAttachedOrElse(DIRECTION, Direction.DOWN);
        }
        return Direction.DOWN;
    }

    public static boolean isNormal(final Entity entity) {
        return of(entity) == Direction.DOWN;
    }

    /**
     * Turns a player's gravity. Keeps the middle of their hitbox in place, so turning never
     * pushes them into a wall or the floor.
     */
    public static void set(final ServerPlayer player, final Direction gravity) {
        Direction old = of(player);
        if (old == gravity) {
            return;
        }

        Vec3 center = player.getBoundingBox().getCenter();
        if (gravity == Direction.DOWN) {
            player.removeAttached(DIRECTION);
        } else {
            player.setAttached(DIRECTION, gravity);
        }

        double halfHeight = player.getBbHeight() / 2.0;
        Vec3 feet = center.subtract(GravityMath.toWorld(0.0, halfHeight, 0.0, gravity));
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.teleportTo(feet.x, feet.y, feet.z);
    }
}
