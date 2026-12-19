package org.craftamethyst.luminara.common.mixin.core.world.inventory;

import net.minecraft.world.inventory.GrindstoneMenu;

import org.bukkit.Location;
import org.craftamethyst.luminara.common.bridge.core.inventory.container.PosContainerBridge;
import org.craftamethyst.luminara.common.mixin.core.world.SimpleContainerMixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net/minecraft/world/inventory/GrindstoneMenu$1")
public abstract class GrindstoneContainer1Mixin extends SimpleContainerMixin {

    @Shadow(
            aliases = {"this$0", "f_39594_"},
            remap = false)
    private GrindstoneMenu outerThis;

    @Override
    public Location getLocation() {
        return ((PosContainerBridge) outerThis).bridge$getWorldLocation();
    }
}
