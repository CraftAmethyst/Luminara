package org.craftamethyst.luminara.common.mixin.core.world.entity.item;

import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.bukkit.Bukkit;
import org.bukkit.entity.Item;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.PlayerInventoryBridge;
import org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerEntityBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin_Fabric {

    @Shadow public int pickupDelay;

    /**
     * @author CrystalWinter666
     * @reason Dispatch the Paper and Bukkit player pickup events on Fabric.
     */
    @Overwrite
    public void playerTouch(Player player) {
        if (!((ItemEntity) (Object) this).level().isClientSide) {
            if (this.pickupDelay > 0) return;

            // Keep vanilla locals first: Bumblezone captures the stack in slot 2.
            ItemStack stack = ((ItemEntity) (Object) this).getItem();
            net.minecraft.world.item.Item item = stack.getItem();
            int originalCount = stack.getCount();
            ItemEntity itemEntity = (ItemEntity) (Object) this;
            int canHold = ((PlayerInventoryBridge) player.getInventory()).bridge$canHold(stack);
            int remaining = originalCount - canHold;
            org.bukkit.entity.Player bukkitPlayer =
                    ((ServerPlayerEntityBridge) player).bridge$getBukkitEntity();
            Item bukkitItem =
                    (Item)
                            ((org.craftamethyst.luminara.common.bridge.core.entity.EntityBridge)
                                            itemEntity)
                                    .bridge$getBukkitEntity();

            if (this.pickupDelay <= 0) {
                PlayerAttemptPickupItemEvent attemptEvent =
                        new PlayerAttemptPickupItemEvent(bukkitPlayer, bukkitItem, remaining);
                Bukkit.getPluginManager().callEvent(attemptEvent);
                if (attemptEvent.isCancelled()) {
                    if (attemptEvent.getFlyAtPlayer())
                        luminara$take(player, itemEntity, originalCount);
                    return;
                }
            }

            if (this.pickupDelay <= 0 && canHold > 0) {
                stack.setCount(canHold);
                PlayerPickupItemEvent legacyEvent =
                        new PlayerPickupItemEvent(bukkitPlayer, bukkitItem, remaining);
                legacyEvent.setCancelled(!((PlayerEntityBridge) player).bridge$canPickUpLoot());
                Bukkit.getPluginManager().callEvent(legacyEvent);
                if (legacyEvent.isCancelled()) {
                    stack.setCount(canHold + remaining);
                    return;
                }

                EntityPickupItemEvent pickupEvent =
                        new EntityPickupItemEvent(bukkitPlayer, bukkitItem, remaining);
                pickupEvent.setCancelled(!((PlayerEntityBridge) player).bridge$canPickUpLoot());
                Bukkit.getPluginManager().callEvent(pickupEvent);
                if (pickupEvent.isCancelled()) {
                    stack.setCount(canHold + remaining);
                    return;
                }

                stack = luminara$resolvePickupStack(itemEntity, stack, canHold + remaining);
                this.pickupDelay = 0;
            } else if (this.pickupDelay == 0) {
                this.pickupDelay = -1;
            }

            if (this.pickupDelay == 0
                    && (itemEntity.target == null || itemEntity.target.equals(player.getUUID()))
                    && player.getInventory().add(stack)) {
                player.take(itemEntity, originalCount);
                if (stack.isEmpty()) {
                    itemEntity.discard();
                    stack.setCount(originalCount);
                }
                player.awardStat(Stats.ITEM_PICKED_UP.get(item), originalCount);
                player.onItemPickup(itemEntity);
            }
        }
    }

    // Framework injects at the sole vanilla getItem() call in playerTouch, before Bukkit events.
    @Unique
    private static ItemStack luminara$resolvePickupStack(
            ItemEntity itemEntity, ItemStack original, int count) {
        ItemStack current = itemEntity.getItem();
        if (!original.equals(current)) return current;
        original.setCount(count);
        return original;
    }

    @Unique
    private void luminara$take(Player player, ItemEntity itemEntity, int count) {
        player.take(itemEntity, count);
    }
}
