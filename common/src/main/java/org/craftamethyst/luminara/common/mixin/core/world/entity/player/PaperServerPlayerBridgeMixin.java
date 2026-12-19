package org.craftamethyst.luminara.common.mixin.core.world.entity.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;

import org.craftamethyst.luminara.common.bridge.core.entity.player.PaperServerPlayerBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerPlayer.class)
public abstract class PaperServerPlayerBridgeMixin implements PaperServerPlayerBridge {
    @Shadow public int containerCounter;

    @Shadow private ContainerSynchronizer containerSynchronizer;

    @Invoker("nextContainerCounter")
    protected abstract void arclight$invokeNextContainerCounter();

    @Invoker("doCloseContainer")
    protected abstract void arclight$invokeDoCloseContainer();

    @Override
    public int bridge$nextContainerId() {
        arclight$invokeNextContainerCounter();
        return containerCounter;
    }

    @Override
    public void bridge$sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {
        containerSynchronizer.sendSlotChange(menu, slot, stack);
    }

    @Override
    public void bridge$closeContainer(
            org.bukkit.event.inventory.InventoryCloseEvent.Reason reason) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        org.craftamethyst.luminara.common.bridge.core.entity.player.ServerPlayerPaperStateBridge
                state =
                        (org.craftamethyst.luminara.common.bridge.core.entity.player
                                        .ServerPlayerPaperStateBridge)
                                player;
        state.bridge$setClosingContainerWithReason(true);
        try {
            org.bukkit.craftbukkit.v.event.CraftEventFactory.handleInventoryCloseEvent(
                    player, reason);
            player.connection.send(
                    new net.minecraft.network.protocol.game.ClientboundContainerClosePacket(
                            player.containerMenu.containerId));
            this.arclight$invokeDoCloseContainer();
        } finally {
            state.bridge$setClosingContainerWithReason(false);
        }
    }
}
