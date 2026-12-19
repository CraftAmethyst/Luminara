package org.craftamethyst.luminara.common.bridge.core.entity.vehicle;

public interface BoatBridge {
    double bridge$getMaxSpeed();

    void bridge$setMaxSpeed(double maxSpeed);

    double bridge$getOccupiedDeceleration();

    void bridge$setOccupiedDeceleration(double occupiedDeceleration);

    double bridge$getUnoccupiedDeceleration();

    void bridge$setUnoccupiedDeceleration(double unoccupiedDeceleration);

    boolean bridge$getWorkOnLand();

    void bridge$setWorkOnLand(boolean workOnLand);
}
