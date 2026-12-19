package org.craftamethyst.luminara.common.mixin.core.server.level.dimension.end;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;

import org.craftamethyst.luminara.common.bridge.core.world.level.dimension.end.EndDragonFightBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.ArrayList;
import java.util.List;

@Mixin(EndDragonFight.class)
public abstract class EndDragonFightBridgeMixin implements EndDragonFightBridge {
    @Shadow @Final private ServerLevel level;
    @Shadow @Final private ObjectArrayList<Integer> gateways;

    @Invoker("spawnNewGateway")
    protected abstract void bridge$invokeSpawnNewGateway();

    @Override
    public boolean bridge$spawnNewGatewayIfPossible() {
        if (this.gateways.isEmpty()) {
            return false;
        }
        this.bridge$invokeSpawnNewGateway();
        return true;
    }

    @Override
    public List<EndCrystal> bridge$getSpikeCrystals() {
        final List<EndCrystal> crystals = new ArrayList<>();
        for (final SpikeFeature.EndSpike spike : SpikeFeature.getSpikesForLevel(this.level)) {
            crystals.addAll(
                    this.level.getEntitiesOfClass(EndCrystal.class, spike.getTopBoundingBox()));
        }
        return crystals;
    }

    @Override
    public int bridge$getRemainingGatewayCount() {
        return this.gateways.size();
    }
}
