package org.craftamethyst.luminara.common.mixin.core.world.entity.vehicle;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.phys.Vec3;

import org.bukkit.util.Vector;
import org.craftamethyst.luminara.common.bridge.core.entity.vehicle.MinecartBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartPaperMixin_Fabric implements MinecartBridge {
    public boolean slowWhenEmpty = true;
    public double maxSpeed = 0.4D;
    private double derailedX = 0.5D;
    private double derailedY = 0.5D;
    private double derailedZ = 0.5D;
    private double flyingX = 0.95D;
    private double flyingY = 0.95D;
    private double flyingZ = 0.95D;

    @Overwrite
    protected double getMaxSpeed() {
        return maxSpeed;
    }

    @Overwrite
    protected void comeOffTrack() {
        AbstractMinecart minecart = (AbstractMinecart) (Object) this;
        double speed = this.getMaxSpeed();
        Vec3 movement = minecart.getDeltaMovement();
        minecart.setDeltaMovement(
                Mth.clamp(movement.x, -speed, speed),
                movement.y,
                Mth.clamp(movement.z, -speed, speed));
        if (minecart.onGround()) {
            minecart.setDeltaMovement(
                    new Vec3(
                            minecart.getDeltaMovement().x * this.derailedX,
                            minecart.getDeltaMovement().y * this.derailedY,
                            minecart.getDeltaMovement().z * this.derailedZ));
        }
        minecart.move(MoverType.SELF, minecart.getDeltaMovement());
        if (!minecart.onGround()) {
            minecart.setDeltaMovement(
                    new Vec3(
                            minecart.getDeltaMovement().x * this.flyingX,
                            minecart.getDeltaMovement().y * this.flyingY,
                            minecart.getDeltaMovement().z * this.flyingZ));
        }
    }

    @Redirect(
            method = "applyNaturalSlowdown",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;isVehicle()Z"))
    private boolean luminara$slowWhenEmpty(AbstractMinecart minecart) {
        return minecart.isVehicle() || !slowWhenEmpty;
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
    public boolean bridge$isSlowWhenEmpty() {
        return slowWhenEmpty;
    }

    @Override
    public void bridge$setSlowWhenEmpty(boolean slowWhenEmpty) {
        this.slowWhenEmpty = slowWhenEmpty;
    }

    @Override
    public Vector bridge$getFlyingVelocityMod() {
        return new Vector(flyingX, flyingY, flyingZ);
    }

    @Override
    public void bridge$setFlyingVelocityMod(Vector flyingVelocityMod) {
        flyingX = flyingVelocityMod.getX();
        flyingY = flyingVelocityMod.getY();
        flyingZ = flyingVelocityMod.getZ();
    }

    @Override
    public Vector bridge$getDerailedVelocityMod() {
        return new Vector(derailedX, derailedY, derailedZ);
    }

    @Override
    public void bridge$setDerailedVelocityMod(Vector derailedVelocityMod) {
        derailedX = derailedVelocityMod.getX();
        derailedY = derailedVelocityMod.getY();
        derailedZ = derailedVelocityMod.getZ();
    }
}
