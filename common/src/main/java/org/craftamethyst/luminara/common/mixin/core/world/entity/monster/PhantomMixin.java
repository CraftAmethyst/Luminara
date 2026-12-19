package org.craftamethyst.luminara.common.mixin.core.world.entity.monster;

import net.minecraft.world.entity.monster.Phantom;

import org.craftamethyst.luminara.common.bridge.core.entity.DaylightBurningEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.PaperSpawningEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.UUID;

@Mixin(Phantom.class)
public abstract class PhantomMixin
        implements DaylightBurningEntityBridge, PaperSpawningEntityBridge {
    @Unique private boolean shouldBurnInDay = true;
    @Unique private UUID luminara$spawningEntity;

    @Override
    public UUID bridge$getSpawningEntity() {
        return this.luminara$spawningEntity;
    }

    @Override
    public void bridge$setSpawningEntity(UUID id) {
        this.luminara$spawningEntity = id;
    }

    @Override
    public boolean bridge$shouldBurnInDay() {
        return this.shouldBurnInDay;
    }

    @Override
    public void bridge$setShouldBurnInDay(boolean shouldBurnInDay) {
        this.shouldBurnInDay = shouldBurnInDay;
    }
}
