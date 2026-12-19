package org.craftamethyst.luminara.common.mixin.core.world.entity.vehicle;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;

import org.craftamethyst.luminara.common.bridge.core.entity.vehicle.BoatBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Boat.class)
public abstract class BoatPaperMixin_Fabric implements BoatBridge {
    public double maxSpeed = 0.4D;
    public double occupiedDeceleration = 0.2D;
    public double unoccupiedDeceleration = -1.0D;
    public boolean landBoats = false;

    @Shadow private Boat.Status status;

    @Inject(method = "controlBoat", at = @At("HEAD"), cancellable = true)
    private void luminara$disableLandControl(CallbackInfo ci) {
        if (this.status == Boat.Status.ON_LAND && !this.landBoats) {
            ci.cancel();
        }
    }

    @Inject(method = "controlBoat", at = @At("RETURN"))
    private void luminara$clampBoatSpeed(CallbackInfo ci) {
        Vec3 movement = ((Entity) (Object) this).getDeltaMovement();
        double horizontalSpeed = movement.horizontalDistance();
        if (horizontalSpeed > this.maxSpeed) {
            double scale = this.maxSpeed / horizontalSpeed;
            ((Entity) (Object) this)
                    .setDeltaMovement(new Vec3(movement.x * scale, movement.y, movement.z * scale));
        }
    }

    @Inject(method = "floatBoat", at = @At("RETURN"))
    private void luminara$applyBoatDeceleration(CallbackInfo ci) {
        double deceleration =
                ((Entity) (Object) this).getPassengers().isEmpty()
                        ? this.unoccupiedDeceleration
                        : this.occupiedDeceleration;
        if (deceleration >= 0.0D) {
            Vec3 movement = ((Entity) (Object) this).getDeltaMovement();
            ((Entity) (Object) this)
                    .setDeltaMovement(
                            new Vec3(
                                    movement.x * deceleration,
                                    movement.y,
                                    movement.z * deceleration));
        }
    }

    @Override
    public double bridge$getMaxSpeed() {
        return maxSpeed;
    }

    @Override
    public void bridge$setMaxSpeed(double maxSpeed) {
        this.maxSpeed = maxSpeed;
    }

    @Override
    public double bridge$getOccupiedDeceleration() {
        return occupiedDeceleration;
    }

    @Override
    public void bridge$setOccupiedDeceleration(double occupiedDeceleration) {
        this.occupiedDeceleration = occupiedDeceleration;
    }

    @Override
    public double bridge$getUnoccupiedDeceleration() {
        return unoccupiedDeceleration;
    }

    @Override
    public void bridge$setUnoccupiedDeceleration(double unoccupiedDeceleration) {
        this.unoccupiedDeceleration = unoccupiedDeceleration;
    }

    @Override
    public boolean bridge$getWorkOnLand() {
        return landBoats;
    }

    @Override
    public void bridge$setWorkOnLand(boolean workOnLand) {
        this.landBoats = workOnLand;
    }
}
