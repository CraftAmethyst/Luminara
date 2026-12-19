package org.craftamethyst.luminara.common.mixin.core.world.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.apache.logging.log4j.Logger;
import org.bukkit.craftbukkit.v.util.CraftMagicNumbers;
import org.craftamethyst.luminara.common.bridge.core.item.ItemStackMetaBridge;
import org.craftamethyst.luminara.common.mod.util.log.ArclightI18nLogger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin_Fabric implements ItemStackMetaBridge {
    private static final Logger LOG = ArclightI18nLogger.getLogger("ItemStack");

    @Mutable @Shadow @Final private Item item;

    @Override
    public void bridge$setItem(Item item) {
        this.item = item;
    }

    @Override
    public void bridge$convertStack(int version) {
        if (0 < version && version < CraftMagicNumbers.INSTANCE.getDataVersion()) {
            LOG.warn("i18n.legacy-itemstack", this);
        }
    }
}
