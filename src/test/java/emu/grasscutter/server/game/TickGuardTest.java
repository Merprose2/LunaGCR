package emu.grasscutter.server.game;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TickGuardTest {
    @Test
    void throwingItemDoesNotSkipTheRest() {
        var guard = new TickGuard((m, e) -> {});
        var ticked = new ArrayList<Integer>();
        int failed =
                guard.runEach(
                        List.of(1, 2, 3, 4),
                        i -> "World " + i,
                        i -> {
                            if (i == 2) throw new IllegalStateException("boom");
                            ticked.add(i);
                        });
        assertEquals(1, failed);
        assertEquals(List.of(1, 3, 4), ticked);
        assertEquals(1, guard.consecutiveFailures("World 2"));
    }

    @Test
    void assertionErrorIsContainedAndFailureCounterResets() {
        var guard = new TickGuard((m, e) -> {});
        assertFalse(guard.run("Scheduler", () -> { throw new AssertionError("x"); }));
        assertFalse(guard.run("Scheduler", () -> { throw new NullPointerException(); }));
        assertEquals(2, guard.consecutiveFailures("Scheduler"));
        assertTrue(guard.run("Scheduler", () -> {}));
        assertEquals(0, guard.consecutiveFailures("Scheduler"));
    }
}
