package org.craftamethyst.luminara.common.mixin.core.world.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ExperienceOrb;

import org.bukkit.Bukkit;
import org.craftamethyst.luminara.common.bridge.core.entity.ExperienceOrbBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbPaperMixin implements ExperienceOrbBridge {
    @Invoker("xpToDurability")
    protected abstract int arclight$invokeXpToDurability(int amount);

    @Invoker("durabilityToXp")
    protected abstract int arclight$invokeDurabilityToXp(int amount);

    @Override
    public int bridge$xpToDurability(int amount) {
        return this.arclight$invokeXpToDurability(amount);
    }

    @Override
    public int bridge$durabilityToXp(int amount) {
        return this.arclight$invokeDurabilityToXp(amount);
    }

    @Unique private UUID luminara$triggerEntityId;
    @Unique private UUID luminara$sourceEntityId;

    @Unique
    private org.bukkit.entity.ExperienceOrb.SpawnReason luminara$spawnReason =
            org.bukkit.entity.ExperienceOrb.SpawnReason.UNKNOWN;

    @Override
    public UUID bridge$getTriggerEntityId() {
        return this.luminara$triggerEntityId;
    }

    @Override
    public void bridge$setTriggerEntityId(UUID triggerEntityId) {
        this.luminara$triggerEntityId = triggerEntityId;
    }

    @Override
    public UUID bridge$getSourceEntityId() {
        return this.luminara$sourceEntityId;
    }

    @Override
    public void bridge$setSourceEntityId(UUID sourceEntityId) {
        this.luminara$sourceEntityId = sourceEntityId;
    }

    @Override
    public org.bukkit.entity.ExperienceOrb.SpawnReason bridge$getSpawnReason() {
        return this.luminara$spawnReason;
    }

    @Override
    public void bridge$setSpawnReason(org.bukkit.entity.ExperienceOrb.SpawnReason spawnReason) {
        this.luminara$spawnReason = spawnReason;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void luminara$savePaperData(CompoundTag tag, CallbackInfo ci) {
        CompoundTag paperData = new CompoundTag();
        if (this.luminara$sourceEntityId != null) {
            paperData.putUUID("source", this.luminara$sourceEntityId);
        }
        if (this.luminara$triggerEntityId != null) {
            paperData.putUUID("trigger", this.luminara$triggerEntityId);
        }
        if (this.luminara$spawnReason != null
                && this.luminara$spawnReason
                        != org.bukkit.entity.ExperienceOrb.SpawnReason.UNKNOWN) {
            paperData.putString("reason", this.luminara$spawnReason.name());
        }
        tag.put("Paper.ExpData", paperData);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void luminara$loadPaperData(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains("Paper.ExpData", 10)) {
            return;
        }
        CompoundTag paperData = tag.getCompound("Paper.ExpData");
        if (paperData.hasUUID("source")) {
            this.luminara$sourceEntityId = paperData.getUUID("source");
        }
        if (paperData.hasUUID("trigger")) {
            this.luminara$triggerEntityId = paperData.getUUID("trigger");
        }
        if (paperData.contains("reason")) {
            String reason = paperData.getString("reason");
            try {
                this.luminara$spawnReason =
                        org.bukkit.entity.ExperienceOrb.SpawnReason.valueOf(reason);
            } catch (IllegalArgumentException exception) {
                Bukkit.getLogger()
                        .warning(
                                "Invalid spawnReason set for experience orb: "
                                        + exception.getMessage()
                                        + " - "
                                        + reason);
            }
        }
    }
}
