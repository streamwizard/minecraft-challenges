package org.streamwizard.challenges.gravityflip.gravity;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * Converts between world space and a player's local space.
 *
 * <p>Local space is the world as the player feels it: local -Y is the gravity direction,
 * so "down" for the player. Gravity only points along the six axes, so every conversion
 * just swaps and flips coordinates. No trig, no rounding errors.
 *
 * <p>Inspired by Gravity Changer (MIT): https://github.com/NightEpiphany/gravity-changer-1.21.1
 */
public final class GravityMath {

    /** Turns a local vector into world space. Index: {@link Direction#get3DDataValue()}. */
    private static final Quaternionf[] LOCAL_TO_WORLD = new Quaternionf[6];

    static {
        // Built from toWorld() itself, so the rotation always matches the coordinate swaps.
        for (Direction gravity : Direction.values()) {
            Vec3 x = toWorld(1, 0, 0, gravity);
            Vec3 y = toWorld(0, 1, 0, gravity);
            Vec3 z = toWorld(0, 0, 1, gravity);
            Matrix3f columns = new Matrix3f(
                (float) x.x, (float) x.y, (float) x.z,
                (float) y.x, (float) y.y, (float) y.z,
                (float) z.x, (float) z.y, (float) z.z
            );
            LOCAL_TO_WORLD[gravity.get3DDataValue()] = new Quaternionf().setFromNormalized(columns);
        }
    }

    private GravityMath() {
    }

    public static Vec3 toWorld(final double x, final double y, final double z, final Direction gravity) {
        return switch (gravity) {
            case DOWN -> new Vec3(x, y, z);
            case UP -> new Vec3(-x, -y, z);
            case NORTH -> new Vec3(x, -z, y);
            case SOUTH -> new Vec3(-x, -z, -y);
            case WEST -> new Vec3(y, -z, -x);
            case EAST -> new Vec3(-y, -z, x);
        };
    }

    public static Vec3 toLocal(final double x, final double y, final double z, final Direction gravity) {
        return switch (gravity) {
            case DOWN -> new Vec3(x, y, z);
            case UP -> new Vec3(-x, -y, z);
            case NORTH -> new Vec3(x, z, -y);
            case SOUTH -> new Vec3(-x, -z, -y);
            case WEST -> new Vec3(-z, x, -y);
            case EAST -> new Vec3(z, -x, -y);
        };
    }

    public static Vec3 toWorld(final Vec3 local, final Direction gravity) {
        return toWorld(local.x, local.y, local.z, gravity);
    }

    public static Vec3 toLocal(final Vec3 world, final Direction gravity) {
        return toLocal(world.x, world.y, world.z, gravity);
    }

    public static AABB toWorld(final AABB local, final Direction gravity) {
        return new AABB(toWorld(local.minX, local.minY, local.minZ, gravity), toWorld(local.maxX, local.maxY, local.maxZ, gravity));
    }

    public static AABB toLocal(final AABB world, final Direction gravity) {
        return new AABB(toLocal(world.minX, world.minY, world.minZ, gravity), toLocal(world.maxX, world.maxY, world.maxZ, gravity));
    }

    /** The world direction that the player calls {@code localDirection}. */
    public static Direction toWorld(final Direction localDirection, final Direction gravity) {
        Vec3 v = toWorld(localDirection.getStepX(), localDirection.getStepY(), localDirection.getStepZ(), gravity);
        return Direction.getNearest((int) Math.round(v.x), (int) Math.round(v.y), (int) Math.round(v.z), Direction.DOWN);
    }

    /** Hitbox standing on {@code feet}, pointing away from gravity. */
    public static AABB makeBox(final EntityDimensions dimensions, final Vec3 feet, final Direction gravity) {
        if (gravity == Direction.DOWN) {
            return dimensions.makeBoundingBox(feet);
        }
        double half = dimensions.width() / 2.0;
        AABB local = new AABB(-half, 0.0, -half, half, dimensions.height(), half);
        return toWorld(local, gravity).move(feet);
    }

    /** Rotation that turns local space into world space. A new copy, safe to change. */
    public static Quaternionf localToWorld(final Direction gravity) {
        return new Quaternionf(LOCAL_TO_WORLD[gravity.get3DDataValue()]);
    }
}
