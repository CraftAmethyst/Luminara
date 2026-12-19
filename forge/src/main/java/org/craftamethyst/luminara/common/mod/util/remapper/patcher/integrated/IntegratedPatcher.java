package org.craftamethyst.luminara.common.mod.util.remapper.patcher.integrated;

import io.izzel.arclight.api.PluginPatcher;

import org.objectweb.asm.tree.ClassNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public class IntegratedPatcher implements PluginPatcher {

    private static final Map<String, BiConsumer<ClassNode, ClassRepo>> SPECIFIC =
            new HashMap<>() {};
    private static final List<BiConsumer<ClassNode, ClassRepo>> GENERAL = new ArrayList<>();

    static {
        SPECIFIC.put("com/sk89q/worldedit/bukkit/BukkitAdapter", WorldEdit::handleBukkitAdapter);
        SPECIFIC.put(
                "com/sk89q/worldedit/bukkit/adapter/BukkitImplLoader",
                WorldEdit::handleBukkitImplLoader);
        SPECIFIC.put("com/sk89q/worldedit/bukkit/adapter/Refraction", WorldEdit::handlePickName);
        SPECIFIC.put(
                "com/fastasyncworldedit/bukkit/util/MinecraftVersion",
                WorldEdit::handleFaweMinecraftVersion);
        SPECIFIC.put(
                "com/sk89q/bukkit/util/CommandRegistration",
                WorldEdit::handleFaweCommandRegistration);
        SPECIFIC.put("com/Zrips/CMI/utils/CMIThread", CMI::handleThreadExecutor);
        SPECIFIC.put("net/ess3/nms/refl/ReflUtil$NMSVersion", Essentials::handleNmsVersion);
        SPECIFIC.put("com/earth2me/essentials/Essentials", Essentials::handleLoggerInitialization);
        SPECIFIC.put(
                "com/earth2me/essentials/utils/VersionUtil", Essentials::handleServerSupportProbe);
        GENERAL.add(WorldEdit::handleWatchdog);
    }

    @Override
    public void handleClass(ClassNode node, ClassRepo classRepo) {
        BiConsumer<ClassNode, ClassRepo> consumer = SPECIFIC.get(node.name);
        if (consumer != null) {
            consumer.accept(node, classRepo);
        } else {
            for (BiConsumer<ClassNode, ClassRepo> general : GENERAL) {
                general.accept(node, classRepo);
            }
        }
    }
}
