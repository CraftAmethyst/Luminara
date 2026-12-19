package org.craftamethyst.luminara.common.bridge.core.world.level.block.entity;

public interface CampfirePaperBridge {
    boolean bridge$isCookingStopped(int slot);

    void bridge$setCookingStopped(int slot, boolean stopped);
}
