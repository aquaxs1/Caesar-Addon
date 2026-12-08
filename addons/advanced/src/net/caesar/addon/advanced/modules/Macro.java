package net.caesar.addon.advanced.modules;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.class_310;

/**
 * Runs one menu script on its own thread. The script waits and sleeps there and only touches the game through
 * {@link #call} and {@link #run}, which execute on the game thread. Stopping interrupts every wait.
 */
final class Macro {
    /** Thrown inside the script when it was stopped; ends the script quietly. */
    static final class Stopped extends RuntimeException {
        Stopped() {
            super("stopped", null, false, false);
        }
    }

    /** A problem the script tells the player about in plain words. */
    static final class Problem extends RuntimeException {
        Problem(String message) {
            super(message, null, false, false);
        }
    }

    interface Script {
        void run(Macro m) throws Exception;
    }

    private final String name;
    private volatile Thread thread;
    private volatile boolean stopping;

    Macro(String name) {
        this.name = name;
    }

    /**
     * Starts the script (stopping a running one first).
     *
     * @param failed gets a {@link Problem} or any other error, on the game thread
     * @param ended runs on the game thread once the script is over, however it ended
     */
    synchronized void start(Script script, Consumer<Throwable> failed, Runnable ended) {
        this.stop();
        this.stopping = false;
        Thread t = new Thread(() -> {
            Throwable error = null;
            try {
                script.run(this);
            } catch (Stopped stopped) {
                // stopped on purpose
            } catch (Throwable e) {
                if (!this.stopping) {
                    error = e;
                }
            } finally {
                synchronized (this) {
                    if (this.thread == Thread.currentThread()) {
                        this.thread = null;
                    }
                }
                Throwable report = error;
                class_310.method_1551().execute(() -> {
                    if (report != null && failed != null) {
                        failed.accept(report);
                    }
                    if (ended != null) {
                        ended.run();
                    }
                });
            }
        }, this.name);
        t.setDaemon(true);
        this.thread = t;
        t.start();
    }

    synchronized void stop() {
        this.stopping = true;
        Thread t = this.thread;
        this.thread = null;
        if (t != null && t != Thread.currentThread()) {
            t.interrupt();
        }
    }

    boolean running() {
        return this.thread != null;
    }

    void check() {
        if (this.stopping || Thread.currentThread().isInterrupted()) {
            throw new Stopped();
        }
    }

    void sleep(long ms) {
        this.check();
        if (ms > 0) {
            try {
                Thread.sleep(ms);
            } catch (InterruptedException e) {
                throw new Stopped();
            }
        }
        this.check();
    }

    /** Runs on the game thread and returns the result; errors there are thrown here. */
    <T> T call(Supplier<T> task) {
        this.check();
        CompletableFuture<T> result = new CompletableFuture<>();
        class_310.method_1551().execute(() -> {
            try {
                result.complete(task.get());
            } catch (Throwable e) {
                result.completeExceptionally(e);
            }
        });
        try {
            return result.get(15, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            throw new Stopped();
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException(cause);
        } catch (TimeoutException e) {
            throw new Problem("The game did not answer in time");
        }
    }

    void run(Runnable task) {
        this.call(() -> {
            task.run();
            return null;
        });
    }

    /** Waits until the condition (checked on the game thread) is true; false after the timeout. */
    boolean waitFor(BooleanSupplier condition, long timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        while (true) {
            if (this.call(condition::getAsBoolean)) {
                return true;
            }
            if (System.currentTimeMillis() >= end) {
                return false;
            }
            this.sleep(50L);
        }
    }
}
