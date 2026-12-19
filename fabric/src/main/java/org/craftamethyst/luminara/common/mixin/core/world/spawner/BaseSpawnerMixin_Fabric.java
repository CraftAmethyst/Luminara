package org.craftamethyst.luminara.common.mixin.core.world.spawner;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;

import org.bukkit.craftbukkit.v.event.CraftEventFactory;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.craftamethyst.luminara.common.bridge.core.world.server.ServerWorldBridge;
import org.craftamethyst.luminara.common.mod.server.event.PreCreatureSpawnEventDispatcher;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Optional;

@Mixin(BaseSpawner.class)
public abstract class BaseSpawnerMixin_Fabric
        implements org.craftamethyst.luminara.common.bridge.core.world.spawner
                .BaseSpawnerPaperBridge {
    @Shadow public SimpleWeightedRandomList<SpawnData> spawnPotentials;
    @Shadow public int spawnDelay;
    @Shadow public int spawnCount;
    @Shadow public int spawnRange;
    @Shadow public int maxNearbyEntities;

    @Shadow
    protected abstract boolean isNearPlayer(Level level, BlockPos pos);

    @Shadow
    protected abstract void delay(Level level, BlockPos pos);

    @Shadow
    protected abstract SpawnData getOrCreateNextSpawnData(
            @Nullable Level level, RandomSource random, BlockPos pos);

    @org.spongepowered.asm.mixin.gen.Invoker("isNearPlayer")
    protected abstract boolean luminara$invokeIsNearPlayer(Level level, BlockPos pos);

    @org.spongepowered.asm.mixin.gen.Invoker("delay")
    protected abstract void luminara$invokeDelay(Level level, BlockPos pos);

    @org.spongepowered.asm.mixin.gen.Invoker("setNextSpawnData")
    protected abstract void luminara$invokeSetNextSpawnData(
            Level level, BlockPos pos, SpawnData data);

    @Override
    public boolean bridge$isNearPlayer(Level level, BlockPos pos) {
        return luminara$invokeIsNearPlayer(level, pos);
    }

    @Override
    public void bridge$delay(Level level, BlockPos pos) {
        luminara$invokeDelay(level, pos);
    }

    @Override
    public void bridge$setNextSpawnData(Level level, BlockPos pos, SpawnData data) {
        luminara$invokeSetNextSpawnData(level, pos, data);
    }

    /**
     * @author Luminara
     * @reason Dispatch PreCreatureSpawnEvent before loading each spawner entity.
     */
    @Overwrite
    public void serverTick(ServerLevel level, BlockPos pos) {
        if (!this.isNearPlayer(level, pos)) {
            return;
        }

        if (this.spawnDelay == -1) {
            this.delay(level, pos);
        }
        if (this.spawnDelay > 0) {
            --this.spawnDelay;
            return;
        }

        boolean spawned = false;
        RandomSource random = level.getRandom();
        SpawnData spawnData = this.getOrCreateNextSpawnData(level, random, pos);
        for (int i = 0; i < this.spawnCount; ++i) {
            CompoundTag entityTag = spawnData.getEntityToSpawn();
            Optional<EntityType<?>> entityType = EntityType.by(entityTag);
            if (entityType.isEmpty()) {
                this.delay(level, pos);
                return;
            }

            ListTag position = entityTag.getList("Pos", 6);
            int size = position.size();
            double x =
                    size >= 1
                            ? position.getDouble(0)
                            : (double) pos.getX()
                                    + (level.random.nextDouble() - level.random.nextDouble())
                                            * this.spawnRange
                                    + 0.5D;
            double y =
                    size >= 2
                            ? position.getDouble(1)
                            : (double) (pos.getY() + level.random.nextInt(3) - 1);
            double z =
                    size >= 3
                            ? position.getDouble(2)
                            : (double) pos.getZ()
                                    + (level.random.nextDouble() - level.random.nextDouble())
                                            * this.spawnRange
                                    + 0.5D;

            EntityType<?> type = entityType.get();
            if (!level.noCollision(type.getAABB(x, y, z))) {
                continue;
            }

            BlockPos spawnPos = BlockPos.containing(x, y, z);
            if (spawnData.getCustomSpawnRules().isPresent()) {
                if (!type.getCategory().isFriendly()
                        && level.getDifficulty() == Difficulty.PEACEFUL) {
                    continue;
                }
                SpawnData.CustomSpawnRules rules = spawnData.getCustomSpawnRules().get();
                if (!rules.blockLightLimit()
                                .isValueInRange(level.getBrightness(LightLayer.BLOCK, spawnPos))
                        || !rules.skyLightLimit()
                                .isValueInRange(level.getBrightness(LightLayer.SKY, spawnPos))) {
                    continue;
                }
            } else if (!SpawnPlacements.checkSpawnRules(
                    type, level, MobSpawnType.SPAWNER, spawnPos, level.getRandom())) {
                continue;
            }

            var preSpawnEvent =
                    PreCreatureSpawnEventDispatcher.callSpawner(level, type, x, y, z, pos);
            if (preSpawnEvent != null && preSpawnEvent.isCancelled()) {
                spawned = true;
                if (preSpawnEvent.shouldAbortSpawn()) {
                    break;
                }
                continue;
            }

            Entity entity =
                    EntityType.loadEntityRecursive(
                            entityTag,
                            level,
                            loaded -> {
                                loaded.moveTo(x, y, z, loaded.getYRot(), loaded.getXRot());
                                return loaded;
                            });
            if (entity == null) {
                this.delay(level, pos);
                return;
            }

            int nearby =
                    level.getEntitiesOfClass(
                                    entity.getClass(),
                                    new AABB(
                                                    pos.getX(),
                                                    pos.getY(),
                                                    pos.getZ(),
                                                    pos.getX() + 1,
                                                    pos.getY() + 1,
                                                    pos.getZ() + 1)
                                            .inflate(this.spawnRange))
                            .size();
            if (nearby >= this.maxNearbyEntities) {
                this.delay(level, pos);
                return;
            }

            entity.moveTo(
                    entity.getX(),
                    entity.getY(),
                    entity.getZ(),
                    level.random.nextFloat() * 360.0F,
                    0.0F);
            if (entity instanceof Mob mob) {
                if (!mob.checkSpawnRules(level, MobSpawnType.SPAWNER)
                        || !mob.checkSpawnObstruction(level)) {
                    continue;
                }
            }

            if (CraftEventFactory.callSpawnerSpawnEvent(entity, pos).isCancelled()) {
                Entity vehicle = entity.getVehicle();
                if (vehicle != null) {
                    vehicle.discard();
                }
                for (Entity passenger : entity.getIndirectPassengers()) {
                    passenger.discard();
                }
                continue;
            }

            ((ServerWorldBridge) level)
                    .bridge$pushAddEntityReason(CreatureSpawnEvent.SpawnReason.SPAWNER);
            if (!level.tryAddFreshEntityWithPassengers(entity)) {
                this.delay(level, pos);
                return;
            }

            level.levelEvent(2004, pos, 0);
            level.gameEvent(entity, GameEvent.ENTITY_PLACE, spawnPos);
            if (entity instanceof Mob mob) {
                mob.spawnAnim();
            }
            spawned = true;
        }

        if (spawned) {
            this.delay(level, pos);
        }
    }
}
