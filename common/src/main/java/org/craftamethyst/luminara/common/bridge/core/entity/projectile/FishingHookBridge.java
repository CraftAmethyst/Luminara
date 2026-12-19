package org.craftamethyst.luminara.common.bridge.core.entity.projectile;

public interface FishingHookBridge {
    int bridge$getMinWaitTime();

    void bridge$setMinWaitTime(int value);

    int bridge$getMaxWaitTime();

    void bridge$setMaxWaitTime(int value);

    int bridge$getMinLureTime();

    void bridge$setMinLureTime(int value);

    int bridge$getMaxLureTime();

    void bridge$setMaxLureTime(int value);

    float bridge$getMinLureAngle();

    void bridge$setMinLureAngle(float value);

    float bridge$getMaxLureAngle();

    void bridge$setMaxLureAngle(float value);

    boolean bridge$isSkyInfluenced();

    void bridge$setSkyInfluenced(boolean value);

    boolean bridge$isRainInfluenced();

    void bridge$setRainInfluenced(boolean value);

    boolean bridge$getApplyLure();

    void bridge$setApplyLure(boolean value);

    boolean bridge$isInOpenWater();

    int bridge$getTimeUntilLured();

    void bridge$setTimeUntilLured(int ticks);
}
