package org.craftamethyst.luminara.common.mod.server.event;

import io.izzel.tools.collection.XmapList;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.AnimalTameEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.craftbukkit.v.inventory.CraftItemStack;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.craftamethyst.luminara.common.mod.util.ArclightCaptures;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class EntityEventDispatcher {

    @SubscribeEvent(receiveCanceled = true)
    public void onLivingDeath(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer) {
            // handled at ServerPlayerEntityMixin#onDeath
            // Cancelled at
            // org.craftamethyst.luminara.common.mixin.core.world.entity.LivingEntityMixin#arclight$cancelEvent
            // event.setCanceled(true);
            return;
        }
        LivingEntity livingEntity = event.getEntity();
        Collection<ItemEntity> drops = event.getDrops();
        if (!(drops instanceof ArrayList)) {
            drops = new ArrayList<>(drops);
        }
        List<ItemStack> itemStackList =
                XmapList.create(
                        (List<ItemEntity>) drops,
                        ItemStack.class,
                        (ItemEntity entity) -> CraftItemStack.asCraftMirror(entity.getItem()),
                        itemStack -> {
                            ItemEntity itemEntity =
                                    new ItemEntity(
                                            livingEntity.level(),
                                            livingEntity.getX(),
                                            livingEntity.getY(),
                                            livingEntity.getZ(),
                                            CraftItemStack.asNMSCopy(itemStack));
                            itemEntity.setDefaultPickUpDelay();
                            return itemEntity;
                        });
        EntityDeathEvent deathEvent =
                CraftEventFactory.callEntityDeathEvent(
                        livingEntity,
                        itemStackList,
                        com.google.common.util.concurrent.Runnables.doNothing(),
                        event.getSource());
        if (deathEvent.isCancelled()) {
            drops.clear();
            ((org.craftamethyst.luminara.common.bridge.core.entity.LivingEntityBridge) livingEntity)
                    .bridge$setExpToDrop(0);
        }
        // CraftEventFactory owns the committed drops; prevent Forge from spawning captured
        // originals again.
        drops.clear();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityTame(AnimalTameEvent event) {
        event.setCanceled(
                CraftEventFactory.callEntityTameEvent(event.getAnimal(), event.getTamer())
                        .isCancelled());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLightningBolt(EntityStruckByLightningEvent event) {
        ArclightCaptures.captureDamageEventEntity(event.getLightning());
    }
}
