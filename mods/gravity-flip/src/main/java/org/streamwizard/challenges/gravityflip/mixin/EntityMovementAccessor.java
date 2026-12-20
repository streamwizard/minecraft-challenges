package org.streamwizard.challenges.gravityflip.mixin;

import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads {@code Entity.Movement}, a protected record we can't name from outside. */
@Mixin(targets = "net.minecraft.world.entity.Entity$Movement")
public interface EntityMovementAccessor {

    @Accessor("from")
    Vec3 gravityflip$from();

    @Accessor("to")
    Vec3 gravityflip$to();
}
