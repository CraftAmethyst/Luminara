package org.craftamethyst.luminara.common.mixin.core.server.management;

import net.minecraft.server.players.BanListEntry;

import org.craftamethyst.luminara.common.bridge.core.server.management.BanEntryBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Date;

@Mixin(BanListEntry.class)
public class BanEntryMixin implements BanEntryBridge {

    // @formatter:off
    @Shadow @Final protected Date created;

    // @formatter:on

    public Date getCreated() {
        return this.created;
    }

    @Override
    public Date bridge$getCreated() {
        return getCreated();
    }
}
