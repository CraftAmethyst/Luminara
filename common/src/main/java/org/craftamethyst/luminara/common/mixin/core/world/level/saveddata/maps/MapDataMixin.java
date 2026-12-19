package org.craftamethyst.luminara.common.mixin.core.world.level.saveddata.maps;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.CraftServer;
import org.bukkit.craftbukkit.v.CraftWorld;
import org.bukkit.craftbukkit.v.map.CraftMapView;
import org.craftamethyst.luminara.common.bridge.core.world.storage.MapDataBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

@Mixin(MapItemSavedData.class)
public abstract class MapDataMixin implements MapDataBridge {

    // @formatter:off
    @Shadow @Final public ResourceKey<Level> dimension;

    public CraftMapView mapView;
    // @formatter:on
    @Unique public UUID uniqueId;
    @Unique public String id;

    @Shadow @Final private List<MapItemSavedData.HoldingPlayer> carriedBy;

    private CraftServer server;

    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    @Redirect(
            method = "load",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ljava/util/Optional;orElseThrow(Ljava/util/function/Supplier;)Ljava/lang/Object;"))
    private static Object arclight$customDimension(
            Optional<ResourceKey<Level>> optional, Supplier<?> exceptionSupplier, CompoundTag nbt) {
        return optional.orElseGet(
                () -> {
                    UUID uniqueId =
                            nbt.hasUUID("UUID")
                                    ? nbt.getUUID("UUID")
                                    : (nbt.contains("UUIDLeast", 99) && nbt.contains("UUIDMost", 99)
                                            ? new UUID(
                                                    nbt.getLong("UUIDMost"),
                                                    nbt.getLong("UUIDLeast"))
                                            : null);
                    if (uniqueId != null) {
                        CraftWorld world = (CraftWorld) Bukkit.getWorld(uniqueId);
                        if (world != null) {
                            return world.getHandle().dimension();
                        }
                    }
                    throw new IllegalArgumentException(
                            "Invalid map dimension: " + nbt.get("dimension"));
                });
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    public void arclight$init(
            int p_164768_,
            int p_164769_,
            byte p_164770_,
            boolean p_164771_,
            boolean p_164772_,
            boolean p_164773_,
            ResourceKey<Level> p_164774_,
            CallbackInfo ci) {
        this.mapView = new CraftMapView((MapItemSavedData) (Object) this);
        this.server = (CraftServer) Bukkit.getServer();
    }

    @Inject(method = "save", at = @At("HEAD"))
    public void arclight$storeDimension(
            CompoundTag compound, CallbackInfoReturnable<CompoundTag> cir) {
        if (this.uniqueId == null) {
            for (org.bukkit.World world : this.server.getWorlds()) {
                CraftWorld cWorld = (CraftWorld) world;
                if (cWorld.getHandle().dimension() != this.dimension) continue;
                this.uniqueId = cWorld.getUID();
                break;
            }
        }
        if (this.uniqueId != null) {
            compound.putLong("UUIDLeast", this.uniqueId.getLeastSignificantBits());
            compound.putLong("UUIDMost", this.uniqueId.getMostSignificantBits());
        }
    }

    @Inject(method = "load", at = @At("RETURN"))
    private static void arclight$restoreUniqueId(
            CompoundTag compound, CallbackInfoReturnable<MapItemSavedData> cir) {
        long least = compound.getLong("UUIDLeast");
        long most = compound.getLong("UUIDMost");
        if (compound.contains("UUIDLeast", 99) && compound.contains("UUIDMost", 99)) {
            ((MapDataBridge) (Object) cir.getReturnValue())
                    .bridge$setUniqueId(new UUID(most, least));
        }
    }

    @Override
    public void bridge$setId(String id) {
        this.id = id;
    }

    @Override
    public String bridge$getId() {
        return this.id;
    }

    @Override
    public UUID bridge$getUniqueId() {
        return this.uniqueId;
    }

    @Override
    public void bridge$setUniqueId(UUID uniqueId) {
        this.uniqueId = uniqueId;
    }

    @Override
    public List<MapItemSavedData.HoldingPlayer> bridge$getCarriedBy() {
        return this.carriedBy;
    }

    @Override
    public CraftMapView bridge$getMapView() {
        return mapView;
    }
}
