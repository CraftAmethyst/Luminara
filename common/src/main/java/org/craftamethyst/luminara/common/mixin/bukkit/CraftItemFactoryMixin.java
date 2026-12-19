package org.craftamethyst.luminara.common.mixin.bukkit;

import org.bukkit.Material;
import org.bukkit.craftbukkit.v.inventory.CraftItemFactory;
import org.bukkit.craftbukkit.v.inventory.CraftMetaItem;
import org.bukkit.craftbukkit.v.util.CraftLegacy;
import org.bukkit.inventory.meta.ItemMeta;
import org.craftamethyst.luminara.common.bridge.bukkit.MaterialBridge;
import org.craftamethyst.luminara.i18n.conf.MaterialPropertySpec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftItemFactory.class, remap = false)
public class CraftItemFactoryMixin {

    @SuppressWarnings("AmbiguousMixinReference")
    @Inject(method = "getItemMeta*", require = 1, expect = 1, cancellable = true, at = @At("HEAD"))
    private void arclight$getItemMeta(
            Material material, CraftMetaItem meta, CallbackInfoReturnable<ItemMeta> cir) {
        MaterialBridge bridge = (MaterialBridge) (Object) CraftLegacy.fromLegacy(material);
        if (bridge.bridge$getType() != MaterialPropertySpec.MaterialType.VANILLA) {
            cir.setReturnValue(bridge.bridge$itemMetaFactory().apply(meta));
        }
    }
}
