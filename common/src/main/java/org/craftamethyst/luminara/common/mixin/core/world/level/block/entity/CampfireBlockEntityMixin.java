package org.craftamethyst.luminara.common.mixin.core.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.block.CraftBlock;
import org.bukkit.craftbukkit.v.inventory.CraftItemStack;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.block.CampfireStartEvent;
import org.bukkit.inventory.CampfireRecipe;
import org.craftamethyst.luminara.common.bridge.core.item.crafting.IRecipeBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.Optional;

@Mixin(CampfireBlockEntity.class)
public abstract class CampfireBlockEntityMixin extends BlockEntityMixin
        implements org.craftamethyst.luminara.common.bridge.core.world.level.block.entity
                .CampfirePaperBridge {

    @org.spongepowered.asm.mixin.Unique
    private final boolean[] luminara$stopCooking = new boolean[4];

    @Shadow @Final public int[] cookingTime;

    @Shadow @Final private RecipeManager.CachedCheck<Container, CampfireCookingRecipe> quickCheck;

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public static void cookTick(
            Level level, BlockPos pos, BlockState state, CampfireBlockEntity entity) {
        boolean flag = false;

        for (int i = 0; i < entity.getItems().size(); ++i) {
            ItemStack itemstack = entity.getItems().get(i);
            if (!itemstack.isEmpty()) {
                flag = true;
                if (!((org.craftamethyst.luminara.common.bridge.core.world.level.block.entity
                                        .CampfirePaperBridge)
                                entity)
                        .bridge$isCookingStopped(i)) {
                    entity.cookingProgress[i]++;
                }
                if (entity.cookingProgress[i] >= entity.cookingTime[i]) {
                    Container container = new SimpleContainer(itemstack);
                    ItemStack itemstack1 =
                            ((CampfireBlockEntityMixin) (Object) entity)
                                    .quickCheck
                                    .getRecipeFor(container, level)
                                    .map(
                                            p_155305_ -> {
                                                return p_155305_.assemble(
                                                        container, level.registryAccess());
                                            })
                                    .orElse(itemstack);

                    if (!itemstack1.isItemEnabled(level.enabledFeatures())) continue;
                    CraftItemStack source = CraftItemStack.asCraftMirror(itemstack);
                    org.bukkit.inventory.ItemStack result = CraftItemStack.asBukkitCopy(itemstack1);

                    BlockCookEvent blockCookEvent =
                            new BlockCookEvent(CraftBlock.at(level, pos), source, result);
                    Bukkit.getPluginManager().callEvent(blockCookEvent);

                    if (blockCookEvent.isCancelled()) {
                        return;
                    }

                    result = blockCookEvent.getResult();
                    itemstack1 = CraftItemStack.asNMSCopy(result);

                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), itemstack1);
                    entity.getItems().set(i, ItemStack.EMPTY);
                    level.sendBlockUpdated(pos, state, state, 3);
                    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
                }
            }
        }

        if (flag) {
            setChanged(level, pos, state);
        }
    }

    @Shadow
    public abstract Optional<CampfireCookingRecipe> getCookableRecipe(ItemStack p_59052_);

    @Inject(
            method = "placeFood",
            locals = LocalCapture.CAPTURE_FAILHARD,
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lnet/minecraft/world/level/block/entity/CampfireBlockEntity;cookingProgress:[I"))
    private void arclight$cookStart(
            Entity p_238285_,
            ItemStack stack,
            int p_238287_,
            CallbackInfoReturnable<Boolean> cir,
            int i) {
        var event =
                new CampfireStartEvent(
                        CraftBlock.at(this.level, this.worldPosition),
                        CraftItemStack.asCraftMirror(stack),
                        (CampfireRecipe)
                                ((IRecipeBridge) getCookableRecipe(stack).get())
                                        .bridge$toBukkitRecipe());
        Bukkit.getPluginManager().callEvent(event);
        this.cookingTime[i] = event.getTotalCookTime();
    }

    @Override
    public boolean bridge$isCookingStopped(int slot) {
        return this.luminara$stopCooking[slot];
    }

    @Override
    public void bridge$setCookingStopped(int slot, boolean stopped) {
        this.luminara$stopCooking[slot] = stopped;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "load",
            at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
    private void luminara$loadCookingState(
            net.minecraft.nbt.CompoundTag tag,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        byte[] state = tag.getByteArray("Paper.StopCooking");
        for (int i = 0; i < Math.min(state.length, this.luminara$stopCooking.length); i++)
            this.luminara$stopCooking[i] = state[i] != 0;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "saveAdditional",
            at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
    private void luminara$saveCookingState(
            net.minecraft.nbt.CompoundTag tag,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        byte[] state = new byte[this.luminara$stopCooking.length];
        for (int i = 0; i < state.length; i++)
            state[i] = (byte) (this.luminara$stopCooking[i] ? 1 : 0);
        tag.putByteArray("Paper.StopCooking", state);
    }
}
