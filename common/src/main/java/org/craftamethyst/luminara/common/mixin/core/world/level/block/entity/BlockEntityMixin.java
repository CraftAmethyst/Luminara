package org.craftamethyst.luminara.common.mixin.core.world.level.block.entity;

import com.destroystokyo.paper.loottable.PaperLootableInventory;
import com.destroystokyo.paper.loottable.PaperLootableInventoryData;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.bukkit.craftbukkit.v.block.CraftBlock;
import org.bukkit.craftbukkit.v.persistence.CraftPersistentDataContainer;
import org.bukkit.craftbukkit.v.persistence.CraftPersistentDataTypeRegistry;
import org.bukkit.inventory.InventoryHolder;
import org.craftamethyst.luminara.common.bridge.core.tileentity.BlockEntityPaperBridge;
import org.craftamethyst.luminara.common.bridge.core.tileentity.TileEntityBridge;
import org.craftamethyst.luminara.common.bridge.core.world.storage.loot.LootableDataBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin
        implements TileEntityBridge, LootableDataBridge, BlockEntityPaperBridge {

    private static final CraftPersistentDataTypeRegistry DATA_TYPE_REGISTRY =
            new CraftPersistentDataTypeRegistry();
    public CraftPersistentDataContainer persistentDataContainer;
    @Unique private PaperLootableInventoryData arclight$lootableData;
    @Unique private CompoundTag arclight$pendingLootableData;

    // @formatter:off
    @Shadow @Nullable public Level level;

    @Shadow @Final protected BlockPos worldPosition;

    @Shadow
    protected static void setChanged(Level p_155233_, BlockPos p_155234_, BlockState p_155235_) {}

    @Shadow
    public abstract BlockState getBlockState();

    @Shadow
    public abstract void setChanged();

    @Shadow
    public BlockPos getBlockPos() {
        return null;
    }

    @Shadow
    public abstract boolean onlyOpCanSetNbt();

    @Shadow
    public abstract BlockEntityType<?> getType();

    @Shadow
    public void load(CompoundTag p_155245_) {}

    @Shadow
    public void setLevel(Level p_155231_) {}

    // @formatter:on

    @Inject(method = "load", at = @At("RETURN"))
    public void arclight$loadPersistent(CompoundTag compound, CallbackInfo ci) {
        this.persistentDataContainer = new CraftPersistentDataContainer(DATA_TYPE_REGISTRY);

        CompoundTag persistentDataTag = compound.getCompound("PublicBukkitValues");
        if (persistentDataTag != null) {
            this.persistentDataContainer.putAll(persistentDataTag);
        }
        this.arclight$pendingLootableData = compound.copy();
        if (this.arclight$lootableData != null) {
            this.arclight$lootableData.loadNbt(compound);
        }
    }

    @Inject(method = "saveWithoutMetadata", at = @At("RETURN"))
    private void arclight$savePersistent(CallbackInfoReturnable<CompoundTag> cir) {
        if (this.persistentDataContainer != null && !this.persistentDataContainer.isEmpty()) {
            cir.getReturnValue()
                    .put("PublicBukkitValues", this.persistentDataContainer.toTagCompound());
        }
        if (this.arclight$lootableData != null) {
            this.arclight$lootableData.saveNbt(cir.getReturnValue());
        } else if (this.arclight$pendingLootableData != null
                && this.arclight$pendingLootableData.contains("Paper.LootableData")) {
            cir.getReturnValue()
                    .put(
                            "Paper.LootableData",
                            this.arclight$pendingLootableData.get("Paper.LootableData").copy());
        }
    }

    public InventoryHolder getOwner() {
        if (this.level == null) return null;
        org.bukkit.block.Block block = CraftBlock.at(this.level, this.worldPosition);
        org.bukkit.block.BlockState state = block.getState();
        if (state instanceof InventoryHolder) return (InventoryHolder) state;
        return null;
    }

    @Override
    public InventoryHolder bridge$getOwner() {
        return getOwner();
    }

    @Override
    public PaperLootableInventoryData bridge$getLootableData(PaperLootableInventory owner) {
        if (this.arclight$lootableData == null) {
            if (!((Object) this instanceof RandomizableContainerBlockEntity container)) {
                throw new IllegalStateException(
                        "Loot data requested for a non-lootable block entity: "
                                + this.getClass().getName());
            }
            this.arclight$lootableData = new PaperLootableInventoryData(owner);
            if (this.arclight$pendingLootableData != null) {
                this.arclight$lootableData.loadNbt(this.arclight$pendingLootableData);
                this.arclight$pendingLootableData = null;
            }
        }
        return this.arclight$lootableData;
    }

    @Override
    public CraftPersistentDataContainer bridge$getPersistentDataContainer() {
        return this.persistentDataContainer;
    }
}
