package org.craftamethyst.luminara.common.bridge.core.world.level.dimension.end;

import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

import java.util.List;

public interface EndDragonFightBridge {
    boolean bridge$spawnNewGatewayIfPossible();

    List<EndCrystal> bridge$getSpikeCrystals();

    int bridge$getRemainingGatewayCount();
}
