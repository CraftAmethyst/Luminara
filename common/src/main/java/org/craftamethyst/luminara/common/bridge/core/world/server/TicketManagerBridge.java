package org.craftamethyst.luminara.common.bridge.core.world.server;

import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.Map;

public interface TicketManagerBridge {
    <T> boolean bridge$addTicketAtLevel(TicketType<T> type, ChunkPos pos, int level, T value);

    <T> boolean bridge$removeTicketAtLevel(TicketType<T> type, ChunkPos pos, int level, T value);

    <T> boolean bridge$addRegionTicketAtDistance(
            TicketType<T> type, ChunkPos pos, int distance, T value);

    <T> boolean bridge$removeRegionTicketAtDistance(
            TicketType<T> type, ChunkPos pos, int distance, T value);

    boolean bridge$addTicket(long chunkPos, Ticket<?> ticket);

    boolean bridge$removeTicket(long chunkPos, Ticket<?> ticket);

    Collection<Plugin> bridge$getPluginChunkTickets(long chunkPos);

    Map<Plugin, Collection<Long>> bridge$getPluginChunkTickets();

    void bridge$tick();

    <T> void bridge$removeAllTicketsFor(
            TicketType<T> ticketType, int ticketLevel, T ticketIdentifier);
}
