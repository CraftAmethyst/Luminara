package org.craftamethyst.luminara.common.bridge.bukkit;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.PlayerList;

public interface CraftServerBridge {
    boolean bridge$isBukkitServerRunning();

    void bridge$setPlayerList(PlayerList playerList);

    void bridge$removeWorld(ServerLevel world);

    void bridge$reloadPaperWorldConfigurations();

    void bridge$loadPaperWorldConfiguration(ServerLevel world);
}
