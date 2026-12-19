package org.craftamethyst.luminara.common.mixin.forge;

import net.minecraft.server.dedicated.DedicatedServer;
import net.minecrell.terminalconsole.TerminalConsoleAppender;

import org.bukkit.craftbukkit.v.command.ConsoleCommandCompleter;
import org.craftamethyst.luminara.forge.ForgeTerminal;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.Reference;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Attributes.InputFlag;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.AbstractWindowsTerminal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(targets = "net.minecraftforge.server.console.TerminalHandler", remap = false)
public class TerminalHandlerMixin {

    /** Uses the same completion-enabled reader on Forge that Luminara uses on Fabric. */
    @Overwrite(remap = false)
    public static boolean handleCommands(DedicatedServer server) {
        Terminal terminal = ForgeTerminal.getOrCreate();
        if (terminal == null) {
            return false;
        }

        LineReader reader =
                LineReaderBuilder.builder()
                        .appName("Forge")
                        .terminal(terminal)
                        .completer(new ConsoleCommandCompleter(server))
                        .build();
        reader.setOpt(LineReader.Option.DISABLE_EVENT_EXPANSION);
        reader.unsetOpt(LineReader.Option.INSERT_TAB);
        reader.getKeyMaps()
                .values()
                .forEach(keyMap -> keyMap.bind(new Reference(LineReader.COMPLETE_WORD), "\t"));
        if (terminal instanceof AbstractWindowsTerminal) {
            reader.getWidgets()
                    .put(
                            LineReader.CALLBACK_INIT,
                            () -> {
                                var attributes = terminal.getAttributes();
                                attributes.setInputFlag(InputFlag.IGNCR, false);
                                attributes.setInputFlag(InputFlag.ICRNL, true);
                                attributes.setInputFlag(InputFlag.INLCR, false);
                                terminal.setAttributes(attributes);
                                return true;
                            });
        }
        TerminalConsoleAppender.setReader(reader);

        try {
            while (!server.isStopped() && server.isRunning()) {
                final String line;
                try {
                    line = reader.readLine("> ");
                } catch (EndOfFileException ignored) {
                    continue;
                }
                if (line == null) {
                    break;
                }
                String command = line.trim();
                if (!command.isEmpty()) {
                    server.handleConsoleInput(command, server.createCommandSourceStack());
                }
            }
        } catch (UserInterruptException interrupted) {
            server.halt(true);
        } finally {
            TerminalConsoleAppender.setReader(null);
        }
        return true;
    }
}
