package org.craftamethyst.luminara.common.bridge.core.entity;

/** Bridges Paper's per-entity daylight-burning override to the host entity. */
public interface DaylightBurningEntityBridge {
    boolean bridge$shouldBurnInDay();

    void bridge$setShouldBurnInDay(boolean shouldBurnInDay);
}
