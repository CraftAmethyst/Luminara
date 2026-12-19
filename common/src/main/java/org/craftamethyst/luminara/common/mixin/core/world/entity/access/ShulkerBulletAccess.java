package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ShulkerBullet;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ShulkerBullet.class)
public interface ShulkerBulletAccess {
    @Accessor("finalTarget")
    Entity bridge$getTarget();

    @Accessor("finalTarget")
    void bridge$setTarget(Entity target);

    @Invoker("selectNextMoveDirection")
    void bridge$selectNextMoveDirection(Direction.Axis axis);
}
