package org.craftamethyst.luminara.common.mod.util;

import org.craftamethyst.luminara.common.mod.util.log.LuminaraLog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Guarantees that the process exits after the server has completed its shutdown. */
public final class ServerShutdownWatchdog {

    private static final long DEFAULT_GRACE_PERIOD_MILLIS = 5000L;
    private static final String GRACE_PERIOD_PROPERTY = "luminara.shutdown-watchdog-grace-period-millis";
    private static final AtomicBoolean STARTED = new AtomicBoolean();

    private ServerShutdownWatchdog() {}

    public static void start() {
        if (!STARTED.compareAndSet(false, true)) {
            return;
        }
        Thread watchdog =
                new Thread(ServerShutdownWatchdog::awaitTimeout, "Luminara Shutdown Watchdog");
        watchdog.setDaemon(true);
        watchdog.setPriority(Thread.MAX_PRIORITY);
        watchdog.start();
    }

    private static void awaitTimeout() {
        try {
            Thread.sleep(gracePeriodMillis());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        List<String> blockingThreads = findBlockingThreads();
        if (blockingThreads.isEmpty()) {
            return;
        }
        reportBlockingThreads(blockingThreads);
        // halt bypasses shutdown hooks, which may be the threads blocking System.exit.
        Runtime.getRuntime().halt(0);
    }

    private static long gracePeriodMillis() {
        return Math.max(
                0L,
                Long.getLong(GRACE_PERIOD_PROPERTY, DEFAULT_GRACE_PERIOD_MILLIS));
    }

    private static List<String> findBlockingThreads() {
        List<String> threads = new ArrayList<>();
        for (Thread thread : Thread.getAllStackTraces().keySet()) {
            if (!thread.isDaemon()
                    && !thread.getName().equals("DestroyJavaVM")
                    && thread != Thread.currentThread()) {
                threads.add(thread.getName());
            }
        }
        threads.sort(Comparator.naturalOrder());
        return threads;
    }

    private static void reportBlockingThreads(List<String> threads) {
        if (!threads.isEmpty()) {
            LuminaraLog.LOGGER.debug("Threads {} not shutting down", String.join(", ", threads));
            LuminaraLog.LOGGER.info("server.threads.force-exit", threads.size());
        }
    }
}
