package org.craftamethyst.luminara.common.bridge.core.entity;

import org.bukkit.entity.ExperienceOrb;

import java.util.UUID;

public interface ExperienceOrbBridge {
    UUID bridge$getTriggerEntityId();

    void bridge$setTriggerEntityId(UUID triggerEntityId);

    UUID bridge$getSourceEntityId();

    void bridge$setSourceEntityId(UUID sourceEntityId);

    ExperienceOrb.SpawnReason bridge$getSpawnReason();

    void bridge$setSpawnReason(ExperienceOrb.SpawnReason spawnReason);

    int bridge$xpToDurability(int amount);

    int bridge$durabilityToXp(int amount);
}
