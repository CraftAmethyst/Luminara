package org.craftamethyst.luminara.common.mixin.core.network.protocol;

import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.server.RunningOnDifferentThreadException;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.thread.BlockableEventLoop;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v.CraftServer;
import org.craftamethyst.luminara.common.bridge.core.network.play.ServerPlayNetHandlerBridge;
import org.craftamethyst.luminara.common.bridge.core.server.MinecraftServerBridge;
import org.slf4j.Logger;
import org.spigotmc.WatchdogThread;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PacketUtils.class)
public class PacketThreadUtilMixin {

    private static final org.apache.logging.log4j.Logger ARCLIGHT_LOGGER =
            org.craftamethyst.luminara.common.mod.util.log.ArclightI18nLogger.getLogger(
                    "PacketThreadUtil");

    @Shadow @Final private static Logger LOGGER;

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public static <T extends PacketListener> void ensureRunningOnSameThread(
            Packet<T> packetIn, T processor, BlockableEventLoop<?> executor)
            throws RunningOnDifferentThreadException {
        if (!executor.isSameThread()) {
            executor.executeIfPossible(
                    () -> {
                        if (((MinecraftServerBridge) ((CraftServer) Bukkit.getServer()).getServer())
                                        .bridge$hasStopped()
                                || (processor instanceof ServerGamePacketListenerImpl
                                        && ((ServerPlayNetHandlerBridge) processor)
                                                .bridge$processedDisconnect())) {
                            return;
                        }
                        if (processor.isAcceptingMessages()) {
                            try {
                                boolean mainThread =
                                        executor instanceof net.minecraft.server.MinecraftServer;
                                PacketListener previous =
                                        mainThread ? WatchdogThread.beginPacket(processor) : null;
                                try {
                                    packetIn.handle(processor);
                                } finally {
                                    if (mainThread) WatchdogThread.endPacket(previous);
                                }
                            } catch (Exception exception) {
                                if (processor.shouldPropagateHandlingExceptions()) {
                                    throw exception;
                                }
                                ARCLIGHT_LOGGER.error(
                                        "network.packet.handle-failed", packetIn, exception);
                            }
                        } else {
                            LOGGER.debug("Ignoring packet due to disconnection: " + packetIn);
                        }
                    });
            throw RunningOnDifferentThreadException.RUNNING_ON_DIFFERENT_THREAD;
        } else if (((MinecraftServerBridge) ((CraftServer) Bukkit.getServer()).getServer())
                        .bridge$hasStopped()
                || (processor instanceof ServerGamePacketListenerImpl
                        && ((ServerPlayNetHandlerBridge) processor).bridge$processedDisconnect())) {
            throw RunningOnDifferentThreadException.RUNNING_ON_DIFFERENT_THREAD;
        }
    }
}
