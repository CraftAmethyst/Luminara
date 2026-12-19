package org.craftamethyst.luminara.common.bridge.core.world.storage.loot;

import com.destroystokyo.paper.loottable.PaperLootableInventory;
import com.destroystokyo.paper.loottable.PaperLootableInventoryData;

public interface LootableDataBridge {
    PaperLootableInventoryData bridge$getLootableData(PaperLootableInventory owner);
}
