package org.craftamethyst.luminara.forge;

import net.minecrell.terminalconsole.TerminalConsoleAppender;

import org.apache.logging.log4j.LogManager;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;
import org.jline.terminal.impl.jna.win.JnaWinSysTerminal;
import org.jline.utils.OSUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class ForgeTerminal {

    private ForgeTerminal() {}

    public static Terminal getOrCreate() {
        synchronized (TerminalConsoleAppender.class) {
            Terminal current = TerminalConsoleAppender.getTerminal();
            if ((current != null && !(current instanceof DumbTerminal))
                    || !OSUtils.IS_WINDOWS
                    || System.console() == null
                    || "false".equalsIgnoreCase(System.getProperty("terminal.jline"))) {
                return current;
            }

            // Forge initializes Log4j before mods load. Its JLine class loader cannot discover
            // a provider in a mod, and TerminalConsoleAppender 1.2 requires reader identity
            // with its own terminal but exposes no setter for that terminal.
            try {
                var field = TerminalConsoleAppender.class.getDeclaredField("terminal");
                field.setAccessible(true);
                Terminal terminal =
                        JnaWinSysTerminal.createTerminal(
                                "Forge",
                                null,
                                false,
                                StandardCharsets.UTF_8,
                                0,
                                false,
                                Terminal.SignalHandler.SIG_DFL,
                                false);
                field.set(null, terminal);
                return terminal;
            } catch (ReflectiveOperationException
                    | IOException
                    | RuntimeException
                    | LinkageError e) {
                LogManager.getLogger("Luminara")
                        .warn("Could not enable the Windows JLine console", e);
                return current;
            }
        }
    }
}
