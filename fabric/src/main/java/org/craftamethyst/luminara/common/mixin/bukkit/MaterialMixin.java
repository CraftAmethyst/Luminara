package org.craftamethyst.luminara.common.mixin.bukkit;

import com.google.common.collect.ImmutableSet;

import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockState;
import org.bukkit.craftbukkit.v.block.CraftBlock;
import org.bukkit.craftbukkit.v.block.CraftBlockState;
import org.bukkit.craftbukkit.v.block.CraftBlockStates;
import org.bukkit.craftbukkit.v.inventory.*;
import org.bukkit.craftbukkit.v.util.CraftMagicNumbers;
import org.bukkit.craftbukkit.v.util.CraftNamespacedKey;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.material.MaterialData;
import org.craftamethyst.luminara.common.bridge.bukkit.MaterialBridge;
import org.craftamethyst.luminara.common.bridge.core.block.FireBlockBridge;
import org.craftamethyst.luminara.common.mod.util.log.LuminaraLog;
import org.craftamethyst.luminara.i18n.LocalizedException;
import org.craftamethyst.luminara.i18n.conf.MaterialPropertySpec;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Constructor;
import java.util.Set;
import java.util.function.Function;

@Mixin(value = Material.class, remap = false)
public abstract class MaterialMixin implements MaterialBridge {

    private static final Set<String> TYPES =
            ImmutableSet.<String>builder()
                    .add("ARMOR_STAND")
                    .add("BANNER")
                    .add("TILE_ENTITY")
                    .add("BOOK")
                    .add("BOOK_SIGNED")
                    .add("SKULL")
                    .add("LEATHER_ARMOR")
                    .add("MAP")
                    .add("POTION")
                    .add("SPAWN_EGG")
                    .add("ENCHANTED")
                    .add("FIREWORK")
                    .add("FIREWORK_EFFECT")
                    .add("KNOWLEDGE_BOOK")
                    .add("TROPICAL_FISH_BUCKET")
                    .add("CROSSBOW")
                    .add("SUSPICIOUS_STEW")
                    .add("UNSPECIFIC")
                    .add("NULL")
                    .build();

    @Shadow @Mutable @Final public Class<?> data;

    // @formatter:off
    @Shadow @Mutable @Final private NamespacedKey key;

    @Shadow @Mutable @Final private Constructor<? extends MaterialData> ctor;

    // @formatter:on
    private MaterialPropertySpec.MaterialType arclight$type =
            MaterialPropertySpec.MaterialType.VANILLA;
    private MaterialPropertySpec arclight$spec;
    private boolean arclight$block = false, arclight$item = false;
    private Function<CraftMetaItem, ItemMeta> arclight$metaFunc;
    private Function<CraftBlock, BlockState> arclight$stateFunc;

    private static int tryGetMaxStackSize(Item item) {
        try {
            return item.getMaxStackSize();
        } catch (Throwable t) {
            try {
                return item.getMaxStackSize();
            } catch (Throwable t1) {
                return 64;
            }
        }
    }

    private static int tryGetDurability(Item item) {
        try {
            return item.getMaxDamage();
        } catch (Throwable t) {
            try {
                return item.getMaxDamage();
            } catch (Throwable t1) {
                return 0;
            }
        }
    }

    @Shadow
    public abstract boolean isBlock();

    @Override
    public void bridge$setBlock() {
        this.arclight$block = true;
    }

    @Override
    public void bridge$setItem() {
        this.arclight$item = true;
    }

    @Inject(method = "isBlock", cancellable = true, at = @At("HEAD"))
    private void arclight$isBlock(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$type != MaterialPropertySpec.MaterialType.VANILLA) {
            cir.setReturnValue(arclight$block);
        }
    }

    @Inject(method = "isItem", cancellable = true, at = @At("HEAD"))
    private void arclight$isItem(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$type != MaterialPropertySpec.MaterialType.VANILLA) {
            cir.setReturnValue(arclight$item);
        }
    }

    @Inject(method = "isEdible", cancellable = true, at = @At("HEAD"))
    private void arclight$isEdible(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.edible);
        }
    }

    @Inject(method = "isRecord", cancellable = true, at = @At("HEAD"))
    private void arclight$isRecord(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.record);
        }
    }

    @Inject(method = "isSolid", cancellable = true, at = @At("HEAD"))
    private void arclight$isSolid(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.solid);
        }
    }

    @Inject(method = "isAir", cancellable = true, at = @At("HEAD"))
    private void arclight$isAir(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.air);
        }
    }

    @Inject(method = "isTransparent", cancellable = true, at = @At("HEAD"))
    private void arclight$isTransparent(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.transparent);
        }
    }

    @Inject(method = "isFlammable", cancellable = true, at = @At("HEAD"))
    private void arclight$isFlammable(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.flammable);
        }
    }

    @Inject(method = "isBurnable", cancellable = true, at = @At("HEAD"))
    private void arclight$isBurnable(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.burnable);
        }
    }

    @Inject(method = "isFuel", cancellable = true, at = @At("HEAD"))
    private void arclight$isFuel(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.fuel);
        }
    }

    @Inject(method = "isOccluding", cancellable = true, at = @At("HEAD"))
    private void arclight$isOccluding(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.occluding);
        }
    }

    @Inject(method = "hasGravity", cancellable = true, at = @At("HEAD"))
    private void arclight$hasGravity(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.gravity);
        }
    }

    @Inject(method = "isInteractable", cancellable = true, at = @At("HEAD"))
    private void arclight$isInteractable(CallbackInfoReturnable<Boolean> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.interactable);
        }
    }

    @Inject(method = "getHardness", cancellable = true, at = @At("HEAD"))
    private void arclight$getHardness(CallbackInfoReturnable<Float> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.hardness);
        }
    }

    @Inject(method = "getBlastResistance", cancellable = true, at = @At("HEAD"))
    private void arclight$getBlastResistance(CallbackInfoReturnable<Float> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.blastResistance);
        }
    }

    @Inject(method = "getCraftingRemainingItem", cancellable = true, at = @At("HEAD"))
    private void arclight$getCraftingRemainingItem(CallbackInfoReturnable<Material> cir) {
        if (arclight$spec != null && arclight$spec.craftingRemainingItem != null) {
            cir.setReturnValue(
                    CraftMagicNumbers.getMaterial(
                            BuiltInRegistries.ITEM.get(
                                    new ResourceLocation(arclight$spec.craftingRemainingItem))));
        }
    }

    @Inject(method = "getMaxStackSize", cancellable = true, at = @At("HEAD"))
    private void arclight$getMaxStackSize(CallbackInfoReturnable<Integer> cir) {
        if (arclight$spec != null) {
            cir.setReturnValue(arclight$spec.maxStack);
        }
    }

    @Inject(method = "getMaxDurability", cancellable = true, at = @At("HEAD"))
    private void arclight$getMaxDurability(CallbackInfoReturnable<Short> cir) {
        if (arclight$spec != null && arclight$spec.maxDurability != null) {
            cir.setReturnValue(arclight$spec.maxDurability.shortValue());
        }
    }

    @Override
    public MaterialPropertySpec bridge$getSpec() {
        return arclight$spec;
    }

    @Override
    public MaterialPropertySpec.MaterialType bridge$getType() {
        return arclight$type;
    }

    @Override
    public Function<CraftMetaItem, ItemMeta> bridge$itemMetaFactory() {
        return arclight$metaFunc;
    }

    @Override
    public void bridge$setItemMetaFactory(Function<CraftMetaItem, ItemMeta> func) {
        this.arclight$metaFunc = func;
    }

    @Override
    public Function<CraftBlock, BlockState> bridge$blockStateFactory() {
        return arclight$stateFunc;
    }

    @Override
    public void bridge$setBlockStateFactory(Function<CraftBlock, BlockState> func) {
        this.arclight$stateFunc = func;
    }

    @Override
    public void bridge$setupBlock(ResourceLocation key, Block block, MaterialPropertySpec spec) {
        this.arclight$spec = spec.clone();
        arclight$type = MaterialPropertySpec.MaterialType.FORGE;
        arclight$block = true;
        arclight$setupCommon(key, block, block.asItem());
    }

    @Override
    public void bridge$setupVanillaBlock(MaterialPropertySpec spec) {
        if (spec != MaterialPropertySpec.EMPTY) {
            this.arclight$spec = spec.clone();
            this.setupBlockStateFunc();
        }
    }

    @Override
    public void bridge$setupItem(ResourceLocation key, Item item, MaterialPropertySpec spec) {
        this.arclight$spec = spec.clone();
        arclight$type = MaterialPropertySpec.MaterialType.FORGE;
        arclight$item = true;
        arclight$setupCommon(key, null, item);
    }

    @Override
    public boolean bridge$shouldApplyStateFactory() {
        return (this.arclight$type != MaterialPropertySpec.MaterialType.VANILLA
                || (this.arclight$spec != null && this.arclight$spec.blockStateClass != null));
    }

    @SuppressWarnings("unchecked")
    private void arclight$setupCommon(ResourceLocation key, Block block, Item item) {
        this.key = CraftNamespacedKey.fromMinecraft(key);
        if (arclight$spec.materialDataClass != null) {
            try {
                Class<?> data = Class.forName(arclight$spec.materialDataClass);
                if (MaterialData.class.isAssignableFrom(data)) {
                    this.data = data;
                    this.ctor =
                            (Constructor<? extends MaterialData>)
                                    data.getConstructor(Material.class, byte.class);
                }
            } catch (Exception e) {
                LuminaraLog.LOGGER.warn(
                        "material.bad-data-class", arclight$spec.materialDataClass, this);
                LuminaraLog.LOGGER.warn(e);
            }
        }
        if (arclight$spec.maxStack == null) {
            arclight$spec.maxStack = tryGetMaxStackSize(item);
        }
        if (arclight$spec.maxDurability == null) {
            arclight$spec.maxDurability = tryGetDurability(item);
        }
        if (arclight$spec.edible == null) {
            arclight$spec.edible = false;
        }
        if (arclight$spec.record == null) {
            arclight$spec.record = false;
        }
        if (arclight$spec.solid == null) {
            arclight$spec.solid = block != null && block.defaultBlockState().canOcclude();
        }
        if (arclight$spec.air == null) {
            arclight$spec.air = block != null && block.defaultBlockState().isAir();
        }
        if (arclight$spec.transparent == null) {
            arclight$spec.transparent =
                    block != null && block.defaultBlockState().useShapeForLightOcclusion();
        }
        if (arclight$spec.flammable == null) {
            arclight$spec.flammable =
                    block != null && ((FireBlockBridge) Blocks.FIRE).bridge$canBurn(block);
        }
        if (arclight$spec.burnable == null) {
            arclight$spec.burnable =
                    block != null && ((FireBlockBridge) Blocks.FIRE).bridge$canBurn(block);
        }
        if (arclight$spec.fuel == null) {
            Integer burnTime = item == null ? null : FuelRegistry.INSTANCE.get(item);
            arclight$spec.fuel = burnTime != null && burnTime > 0;
        }
        if (arclight$spec.occluding == null) {
            arclight$spec.occluding = arclight$spec.solid;
        }
        if (arclight$spec.gravity == null) {
            arclight$spec.gravity = block instanceof FallingBlock;
        }
        if (arclight$spec.interactable == null) {
            arclight$spec.interactable = true;
        }
        if (arclight$spec.hardness == null) {
            arclight$spec.hardness = block != null ? block.defaultBlockState().destroySpeed : 0;
        }
        if (arclight$spec.blastResistance == null) {
            arclight$spec.blastResistance = block != null ? block.getExplosionResistance() : 0;
        }
        if (arclight$spec.craftingRemainingItem == null) {
            // noinspection deprecation
            arclight$spec.craftingRemainingItem =
                    item != null && item.hasCraftingRemainingItem()
                            ? BuiltInRegistries.ITEM
                                    .getKey(item.getCraftingRemainingItem())
                                    .toString()
                            : null;
        }
        if (arclight$spec.itemMetaType == null) {
            arclight$spec.itemMetaType = "UNSPECIFIC";
        }
        if (TYPES.contains(arclight$spec.itemMetaType)) {
            String type = arclight$spec.itemMetaType;
            this.arclight$metaFunc =
                    meta ->
                            CraftItemFactory.instance()
                                    .createMetaForType(type, (Material) (Object) this, meta);
        } else {
            this.arclight$metaFunc = dynamicMetaCreator(arclight$spec.itemMetaType);
        }
        this.setupBlockStateFunc();
    }

    private void setupBlockStateFunc() {
        if (arclight$spec.blockStateClass != null
                && !arclight$spec.blockStateClass.equalsIgnoreCase("auto")) {
            try {
                Class<?> cl = Class.forName(arclight$spec.blockStateClass);
                if (!CraftBlockState.class.isAssignableFrom(cl)) {
                    throw LocalizedException.checked(
                            "registry.block-state.not-subclass", cl, CraftBlockState.class);
                }
                for (Constructor<?> constructor : cl.getDeclaredConstructors()) {
                    if (constructor.getParameterTypes().length == 1
                            && org.bukkit.block.Block.class.isAssignableFrom(
                                    constructor.getParameterTypes()[0])) {
                        constructor.setAccessible(true);
                        this.arclight$stateFunc =
                                b -> {
                                    try {
                                        return (BlockState) constructor.newInstance(b);
                                    } catch (Exception e) {
                                        throw new RuntimeException(e);
                                    }
                                };
                    }
                }
            } catch (Exception e) {
                if (e instanceof LocalizedException) {
                    LuminaraLog.LOGGER.warn(
                            ((LocalizedException) e).node(), ((LocalizedException) e).args());
                } else {
                    LuminaraLog.LOGGER.warn(
                            "registry.block-state.error", this, arclight$spec.blockStateClass, e);
                }
            }
            if (this.arclight$stateFunc == null) {
                LuminaraLog.LOGGER.warn(
                        "registry.block-state.no-candidate", this, arclight$spec.blockStateClass);
            }
        }
        if (this.arclight$stateFunc == null) {
            this.arclight$stateFunc = CraftBlockStates::getBlockState;
        }
    }

    private Function<CraftMetaItem, ItemMeta> dynamicMetaCreator(String type) {
        Function<CraftMetaItem, ItemMeta> candidate = null;
        try {
            Class<?> cl = Class.forName(type);
            if (!CraftMetaItem.class.isAssignableFrom(cl)) {
                throw LocalizedException.checked(
                        "registry.meta-type.not-subclass", cl, CraftMetaItem.class);
            }
            for (Constructor<?> constructor : cl.getDeclaredConstructors()) {
                Class<?>[] parameterTypes = constructor.getParameterTypes();
                if (parameterTypes.length == 1) {
                    if (parameterTypes[0] == Material.class) {
                        constructor.setAccessible(true);
                        candidate =
                                meta -> {
                                    try {
                                        return (ItemMeta) constructor.newInstance(this);
                                    } catch (Exception e) {
                                        throw new RuntimeException(e);
                                    }
                                };
                        break;
                    } else if (CraftMetaItem.class.isAssignableFrom(parameterTypes[0])) {
                        constructor.setAccessible(true);
                        candidate =
                                meta -> {
                                    try {
                                        return (ItemMeta) constructor.newInstance(meta);
                                    } catch (Exception e) {
                                        throw new RuntimeException(e);
                                    }
                                };
                        break;
                    }
                } else if (parameterTypes.length == 2) {
                    if (parameterTypes[0] == Material.class
                            && CraftMetaItem.class.isAssignableFrom(parameterTypes[1])) {
                        constructor.setAccessible(true);
                        candidate =
                                meta -> {
                                    try {
                                        return (ItemMeta) constructor.newInstance(this, meta);
                                    } catch (Exception e) {
                                        throw new RuntimeException(e);
                                    }
                                };
                        break;
                    } else if (parameterTypes[1] == Material.class
                            && CraftMetaItem.class.isAssignableFrom(parameterTypes[0])) {
                        constructor.setAccessible(true);
                        candidate =
                                meta -> {
                                    try {
                                        return (ItemMeta) constructor.newInstance(meta, this);
                                    } catch (Exception e) {
                                        throw new RuntimeException(e);
                                    }
                                };
                        break;
                    }
                }
            }
        } catch (Exception e) {
            if (e instanceof LocalizedException) {
                LuminaraLog.LOGGER.warn(
                        ((LocalizedException) e).node(), ((LocalizedException) e).args());
            } else {
                LuminaraLog.LOGGER.warn("registry.meta-type.error", this, type, e);
            }
        }
        if (candidate == null) {
            LuminaraLog.LOGGER.warn("registry.meta-type.no-candidate", this, type);
            candidate =
                    meta ->
                            CraftItemFactory.instance()
                                    .createMetaForType(
                                            "UNSPECIFIC", (Material) (Object) this, meta);
        }
        return candidate;
    }
}
