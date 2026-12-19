package org.craftamethyst.luminara.common.mixin.core.world.entity.access;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.ItemBasedSteering;

import org.craftamethyst.luminara.common.bridge.core.entity.ItemBasedSteeringBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemBasedSteering.class)
public abstract class SteeringAccess implements ItemBasedSteeringBridge {
    @Accessor("boostTimeAccessor")
    public abstract EntityDataAccessor<Integer> luminara$getBoostTimeAccessor();

    @Accessor("entityData")
    public abstract SynchedEntityData luminara$getEntityData();

    @Accessor("boosting")
    public abstract void luminara$setBoosting(boolean boosting);

    @Accessor("boostTime")
    public abstract void luminara$setBoostTime(int boostTime);

    @Override
    public void bridge$setBoostTicks(int ticks) {
        luminara$setBoosting(true);
        luminara$setBoostTime(0);
        luminara$getEntityData().set(luminara$getBoostTimeAccessor(), ticks);
    }
}
