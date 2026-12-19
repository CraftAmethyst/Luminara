package org.craftamethyst.luminara.common.mod.util.log;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginLogger;

import java.text.MessageFormat;
import java.util.function.Supplier;
import java.util.logging.ConsoleHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.SimpleFormatter;

/** Plugin logger that routes Bukkit's JUL API through the server's Log4j configuration. */
public class ArclightPluginLogger extends PluginLogger {

    private final java.util.logging.Logger logger;

    public ArclightPluginLogger(Plugin context) {
        super(context);
        String prefix = context.getDescription().getPrefix();
        logger = new Log4jLogger(prefix == null ? context.getName() : prefix);
    }

    public static java.util.logging.Logger getLogger(String name) {
        return JulBridge.getLogger(name, null);
    }

    public static java.util.logging.Logger getLogger(String name, String rb) {
        return JulBridge.getLogger(name, rb);
    }

    public static java.util.logging.Logger createDirectLogger(String name) {
        // Direct loggers are used by CraftServer and PaperPluginLoggerFactory before
        // getLogger() is necessarily called. Install the JUL root bridge here too, so
        // unrelated plugin JUL records cannot reach JUL's default ConsoleHandler.
        JulBridge.install();
        return new Log4jLogger(name);
    }

    @Override
    public void log(LogRecord logRecord) {
        // PluginLogger's own constructor logs before this subclass has assigned its field,
        // so the parent has to keep handling records that arrive that early.
        if (logger == null) {
            super.log(logRecord);
            return;
        }
        logger.log(logRecord);
    }

    // Forge's fallback still uses real JUL loggers so libraries can configure the hierarchy.
    private static final class JulBridge extends Handler {

        static {
            java.util.logging.Logger root = java.util.logging.Logger.getLogger("");
            for (Handler handler : root.getHandlers()) {
                if (handler.getClass() == ConsoleHandler.class) {
                    root.removeHandler(handler);
                }
            }
            root.addHandler(new JulBridge());
        }

        private final SimpleFormatter formatter = new SimpleFormatter();

        private static void install() {
            // Trigger class initialization, which replaces JUL's default handler.
        }

        private static java.util.logging.Logger getLogger(String name, String resourceBundleName) {
            return java.util.logging.Logger.getLogger(name, resourceBundleName);
        }

        @Override
        public void publish(LogRecord record) {
            if (isLoggable(record)) {
                String name = record.getLoggerName();
                Logger delegate =
                        name == null ? LogManager.getRootLogger() : LogManager.getLogger(name);
                delegate.log(
                        Log4jLogger.toLog4jLevel(record.getLevel()),
                        formatter.formatMessage(record),
                        record.getThrown());
            }
        }

        @Override
        public void flush() {}

        @Override
        public void close() {}
    }

    private static final class Log4jLogger extends java.util.logging.Logger {

        private final Logger delegate;

        private Log4jLogger(String name) {
            super(name, null);
            delegate = LogManager.getLogger(name);
        }

        @Override
        public void setParent(java.util.logging.Logger parent) {
            if (getParent() != null) {
                warning("Ignoring attempt to change parent of plugin logger");
            } else {
                log(Level.FINE, "Setting plugin logger parent to {0}", parent);
                super.setParent(parent);
            }
        }

        @Override
        public void log(LogRecord record) {
            if (record == null) return;
            String message = record.getMessage();
            Object[] parameters = record.getParameters();
            if (parameters != null && parameters.length > 0) {
                message = MessageFormat.format(message, parameters);
            }
            delegate.log(toLog4jLevel(record.getLevel()), message, record.getThrown());
        }

        @Override
        public void log(Level level, String message) {
            delegate.log(toLog4jLevel(level), message);
        }

        @Override
        public void log(Level level, String message, Object parameter) {
            delegate.log(toLog4jLevel(level), formatMessage(message, parameter));
        }

        @Override
        public void log(Level level, String message, Object[] parameters) {
            delegate.log(toLog4jLevel(level), formatMessage(message, parameters));
        }

        @Override
        public void log(Level level, String message, Throwable throwable) {
            delegate.log(toLog4jLevel(level), message, throwable);
        }

        @Override
        public void log(Level level, Supplier<String> supplier) {
            if (isLoggable(level)) {
                delegate.log(toLog4jLevel(level), supplier.get());
            }
        }

        private static String formatMessage(String message, Object... parameters) {
            return parameters == null || parameters.length == 0
                    ? message
                    : MessageFormat.format(message, parameters);
        }

        @Override
        public boolean isLoggable(Level level) {
            return delegate.isEnabled(toLog4jLevel(level));
        }

        private static org.apache.logging.log4j.Level toLog4jLevel(Level level) {
            int value = level.intValue();
            if (value >= Level.SEVERE.intValue()) {
                return org.apache.logging.log4j.Level.ERROR;
            }
            if (value >= Level.WARNING.intValue()) {
                return org.apache.logging.log4j.Level.WARN;
            }
            if (value >= Level.INFO.intValue()) {
                return org.apache.logging.log4j.Level.INFO;
            }
            if (value >= Level.CONFIG.intValue()) {
                return org.apache.logging.log4j.Level.DEBUG;
            }
            return org.apache.logging.log4j.Level.TRACE;
        }
    }
}
