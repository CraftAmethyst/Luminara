package org.craftamethyst.luminara.common.mixin.core.world.inventory;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import org.bukkit.craftbukkit.v.entity.CraftHumanEntity;
import org.bukkit.craftbukkit.v.inventory.CraftInventory;
import org.bukkit.inventory.InventoryView;
import org.craftamethyst.luminara.common.bridge.core.inventory.IInventoryBridge;
import org.craftamethyst.luminara.common.bridge.core.inventory.container.ContainerBridge;
import org.craftamethyst.luminara.common.bridge.core.inventory.container.PaperMenuBridge;
import org.craftamethyst.luminara.common.mod.server.ArclightContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractContainerMenu.class)
public abstract class PaperMenuBridgeMixin implements PaperMenuBridge, ContainerBridge {
    @Shadow @Final private MenuType<?> menuType;
    @Shadow private ContainerSynchronizer synchronizer;
    @Shadow private ItemStack remoteCarried;

    @Shadow
    public abstract ItemStack getCarried();

    @Unique private boolean arclight$checkReachable = true;
    @Unique private InventoryView arclight$bukkitView;
    @Unique private Component arclight$title;

    @Override
    public void bridge$setCheckReachable(boolean checkReachable) {
        arclight$checkReachable = checkReachable;
    }

    @Override
    public boolean bridge$isCheckReachable() {
        return arclight$checkReachable;
    }

    @Override
    public void bridge$broadcastCarriedItem() {
        remoteCarried = getCarried().copy();
        if (synchronizer != null) {
            synchronizer.sendCarriedChange((AbstractContainerMenu) (Object) this, remoteCarried);
        }
    }

    @Override
    public InventoryView bridge$getBukkitView() {
        if (arclight$bukkitView == null) {
            arclight$bukkitView =
                    ArclightContainer.createInvView((AbstractContainerMenu) (Object) this);
        }
        return arclight$bukkitView;
    }

    @Override
    public void bridge$transferTo(AbstractContainerMenu other, CraftHumanEntity player) {
        InventoryView source = bridge$getBukkitView();
        InventoryView destination = ((ContainerBridge) other).bridge$getBukkitView();
        ((IInventoryBridge) ((CraftInventory) source.getTopInventory()).getInventory())
                .onClose(player);
        ((IInventoryBridge) ((CraftInventory) source.getBottomInventory()).getInventory())
                .onClose(player);
        ((IInventoryBridge) ((CraftInventory) destination.getTopInventory()).getInventory())
                .onOpen(player);
        ((IInventoryBridge) ((CraftInventory) destination.getBottomInventory()).getInventory())
                .onOpen(player);
    }

    @Override
    public Component bridge$getTitle() {
        if (arclight$title == null) {
            var key = menuType == null ? null : BuiltInRegistries.MENU.getKey(menuType);
            return Component.translatable(key == null ? this.toString() : key.toString());
        }
        return arclight$title;
    }

    @Override
    public void bridge$setTitle(Component title) {
        if (arclight$title == null) {
            arclight$title = title == null ? bridge$getTitle() : title;
        }
    }
}
