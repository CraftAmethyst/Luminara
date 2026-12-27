package org.craftamethyst.luminara.common.mod.util.async;

import static org.junit.jupiter.api.Assertions.*;

import org.craftamethyst.luminara.i18n.conf.AsyncCatcherSpec;
import org.junit.jupiter.api.Test;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

class AsyncCatcherTest {

    private static final Executor DIRECT = Runnable::run;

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

        AsyncCatcher.CheckResult<Integer> result =
                AsyncCatcher.execute(
                        AsyncCatcherSpec.Operation.BLOCK,
                        "effect add",
                        ran::incrementAndGet,
                        DIRECT);

        assertTrue(result.handled());
        assertEquals(1, result.value());
        assertEquals(1, ran.get());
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
    void dispatchRunsTheCallAndReportsNoResult() {
        AtomicBoolean ran = new AtomicBoolean();

        AsyncCatcher.CheckResult<Object> result =
                AsyncCatcher.execute(
                        AsyncCatcherSpec.Operation.DISPATCH,
                        "loot generate",
                        () -> {
                            ran.set(true);
                            return 1;
                        },
                        DIRECT);

        assertTrue(result.handled());
        assertNull(result.value());
        assertTrue(ran.get());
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
