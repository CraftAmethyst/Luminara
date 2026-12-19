package org.craftamethyst.luminara.common.mixin.core.world.entity.projectile;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

import org.craftamethyst.luminara.common.bridge.core.entity.projectile.PaperThrownPotionBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

import javax.annotation.Nullable;

@Mixin(ThrownPotion.class)
public abstract class PaperThrownPotionMixin implements PaperThrownPotionBridge {
    @Invoker("applyWater")
    protected abstract void luminara$applyWater();

    @Invoker("makeAreaOfEffectCloud")
    protected abstract void luminara$makeCloud(ItemStack item, Potion potion);

    @Invoker("applySplash")
    protected abstract void luminara$applySplash(
            List<MobEffectInstance> effects, @Nullable Entity target);

    @Override
    public void bridge$splash() {
        ThrownPotion bottle = (ThrownPotion) (Object) this;
        if (bottle.level().isClientSide()) {
            return;
        }
        ItemStack item = bottle.getItem();
        Potion potion = PotionUtils.getPotion(item);
        List<MobEffectInstance> effects = PotionUtils.getMobEffects(item);
        if (potion == Potions.WATER && effects.isEmpty()) {
            this.luminara$applyWater();
        } else if (bottle.isLingering()) {
            this.luminara$makeCloud(item, potion);
        } else {
            this.luminara$applySplash(effects, null);
        }
        bottle.level()
                .levelEvent(
                        potion.hasInstantEffects() ? 2007 : 2002,
                        bottle.blockPosition(),
                        PotionUtils.getColor(item));
        bottle.discard();
    }
}
