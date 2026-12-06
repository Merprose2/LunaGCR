package emu.grasscutter.server.game;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Isolates the pieces of a server tick, so one exception cannot skip the remaining worlds, players
 * or the scheduler.
 *
 * <p>Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit d99a4411 (per-world / per-player tick
 * isolation).
 */
public final class TickGuard {
    /** Repeat the full stack trace of an unchanged, still-failing target this often (in ticks). */
    static final int REPEAT_EVERY = 60;

    private static final Logger LOGGER = LoggerFactory.getLogger(TickGuard.class);

    private final Map<String, Integer> failingTicks = new ConcurrentHashMap<>();
    private final BiConsumer<String, Throwable> sink;

    public TickGuard() {
        this((message, error) -> LOGGER.error(message, error));
    }

    /** {@code sink} receives each line that is to be logged (tests use it to avoid the server logger). */
    public TickGuard(BiConsumer<String, Throwable> sink) {
        this.sink = sink;
    }

    /** Runs one tick step. Returns false (after logging) when it threw. */
    public boolean run(String what, Runnable step) {
        try {
            step.run();
            this.failingTicks.remove(what);
            return true;
        } catch (Throwable error) {
            if (error instanceof VirtualMachineError && !(error instanceof StackOverflowError)) {
                throw (VirtualMachineError) error;
            }
            this.report(what, error);
            return false;
        }
    }

    /** Runs {@code action} for each item in a snapshot; a throwing item does not stop the rest. */
    public <T> int runEach(Collection<T> items, Function<T, String> label, Consumer<T> action) {
        int failed = 0;
        for (var item : items) {
            if (!this.run(label.apply(item), () -> action.accept(item))) failed++;
        }
        return failed;
    }

    /** One log line per failing target per tick; a target that keeps failing is logged sparsely. */
    private void report(String what, Throwable error) {
        int count = this.failingTicks.merge(what, 1, Integer::sum);
        if (count == 1) {
            this.sink.accept(what + " threw while ticking.", error);
        } else if (count % REPEAT_EVERY == 0) {
            this.sink.accept(
                    what + " has thrown on " + count + " consecutive ticks: " + error, null);
        }
    }

    /** Failure count of a target that is currently failing (0 when healthy). */
    public int consecutiveFailures(String what) {
        return this.failingTicks.getOrDefault(what, 0);
    }
}
