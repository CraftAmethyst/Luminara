package org.craftamethyst.luminara.common.mixin.bukkit;

import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.StandardMessenger;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = StandardMessenger.class, remap = false)
public abstract class StandardMessengerMixin implements Messenger {

    @Redirect(
            method = "validateAndCorrectChannel",
            at =
                    @At(
                            value = "FIELD",
                            target = "Lorg/bukkit/plugin/messaging/Messenger;MAX_CHANNEL_SIZE:I",
                            opcode = Opcodes.GETSTATIC))
    private static int arclight$useChannelLimit() {
        return 64;
    }
}
