package org.craftamethyst.luminara.common.mod.util.async;

import static org.junit.jupiter.api.Assertions.*;

import org.craftamethyst.luminara.i18n.conf.AsyncCatcherSpec;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

class AsyncCatcherTest {

    private static final Executor DIRECT = Runnable::run;

    private static final class QueueExecutor implements Executor {
        private final Deque<Runnable> tasks = new ArrayDeque<>();

        @Override
        public synchronized void execute(Runnable task) {
            tasks.addLast(task);
        }

        synchronized int size() {
            return tasks.size();
        }

        void runNext() {
            Runnable task;
            synchronized (this) {
                task = tasks.removeFirst();
            }
            task.run();
        }
    }

    @Test
    void noneLeavesTheCallUntouched() {
        AtomicBoolean ran = new AtomicBoolean();

        AsyncCatcher.CheckResult<Object> result =
                AsyncCatcher.execute(
                        AsyncCatcherSpec.Operation.NONE,
                        "entity add",
                        () -> {
                            ran.set(true);
                            return 1;
                        },
                        DIRECT);

        assertTrue(result.handled());
        assertNull(result.value());
        assertFalse(ran.get());
    }

    @Test
    void exceptionRejectsTheCallWithoutRunningIt() {
        AtomicBoolean ran = new AtomicBoolean();

        IllegalStateException failure =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                AsyncCatcher.execute(
                                        AsyncCatcherSpec.Operation.EXCEPTION,
                                        "entity add",
                                        () -> {
                                            ran.set(true);
                                            return 1;
                                        },
                                        DIRECT));

        assertEquals("Asynchronous entity add!", failure.getMessage());
        assertFalse(ran.get());
    }

    @Test
    void blockRunsOnTheGivenExecutorAndReturnsItsValue() {
        AtomicInteger ran = new AtomicInteger();
        AtomicReference<String> thread = new AtomicReference<>();
        ExecutorService executor =
                Executors.newSingleThreadExecutor(
                        task -> {
                            Thread worker = new Thread(task, "async-catcher-test");
                            worker.setDaemon(true);
                            return worker;
                        });
        try {
            AsyncCatcher.CheckResult<Integer> result =
                    AsyncCatcher.execute(
                            AsyncCatcherSpec.Operation.BLOCK,
                            "effect add",
                            () -> {
                                thread.set(Thread.currentThread().getName());
                                return ran.incrementAndGet();
                            },
                            executor);

            assertTrue(result.handled());
            assertEquals(1, result.value());
            assertEquals(1, ran.get());
            assertNotEquals(Thread.currentThread().getName(), thread.get());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void blockRethrowsTheUncaughtFailureOfTheReplayedCall() {
        IllegalArgumentException expected = new IllegalArgumentException("boom");

        IllegalArgumentException failure =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                AsyncCatcher.execute(
                                        AsyncCatcherSpec.Operation.BLOCK,
                                        "block place",
                                        () -> {
                                            throw expected;
                                        },
                                        DIRECT));

        assertSame(expected, failure);
    }

    @Test
    void dispatchQueuesTheCallUntilTheExecutorRunsIt() {
        AtomicBoolean ran = new AtomicBoolean();
        QueueExecutor executor = new QueueExecutor();

        AsyncCatcher.CheckResult<Object> result =
                AsyncCatcher.execute(
                        AsyncCatcherSpec.Operation.DISPATCH,
                        "loot generate",
                        () -> {
                            ran.set(true);
                            return 1;
                        },
                        executor);

        assertTrue(result.handled());
        assertNull(result.value());
        assertFalse(ran.get());
        assertEquals(1, executor.size());
        executor.runNext();
        assertTrue(ran.get());
    }

    @Test
    void replayClearsItsThreadLocalAfterFailure() {
        IllegalStateException expected = new IllegalStateException("boom");

        assertThrows(expected.getClass(), () -> AsyncCatcher.replay(() -> {
            throw expected;
        }));

        assertEquals(2, AsyncCatcher.replay(() -> 2));
    }

    @Test
    void replayedCallDoesNotReEnterTheGuard() {
        AtomicBoolean bypassed = new AtomicBoolean();

        AsyncCatcher.execute(
                AsyncCatcherSpec.Operation.BLOCK,
                "entity add",
                () -> {
                    bypassed.set(!AsyncCatcher.check("entity add", () -> 1).handled());
                    return 1;
                },
                DIRECT);

        assertTrue(
                bypassed.get(),
                "the guard must let the replayed call through instead of recursing");
    }
}
