package lab3;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class AsyncSink implements Sink, AutoCloseable {
    private final Sink target;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile RuntimeException failure;

    public AsyncSink(Sink target) {
        this.target = Objects.requireNonNull(target);
    }

    @Override
    public void write(String line) {
        worker.execute(() -> {
            try {
                target.write(line);
            } catch (RuntimeException e) {
                // Report the first failed write on close while letting queued writes finish.
                if (failure == null) {
                    failure = e;
                }
            }
        });
    }

    @Override
    public void close() {
        worker.shutdown();
        boolean interrupted = false;
        while (!worker.isTerminated()) {
            try {
                worker.awaitTermination(1, TimeUnit.DAYS);
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
        if (failure != null) {
            throw failure;
        }
    }
}
