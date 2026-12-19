package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.EnderMan;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EnderMan.class)
public interface EndermanAccess {
    @Invoker("teleport")
    boolean bridge$teleportRandomly();

    @Accessor("DATA_CREEPY")
    static EntityDataAccessor<Boolean> bridge$creepyData() {
        throw new AssertionError();
    }

    @Accessor("DATA_STARED_AT")
    static EntityDataAccessor<Boolean> bridge$staredAtData() {
        throw new AssertionError();
    }
}
