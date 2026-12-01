package com.carrental.platform;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs tasks with the same key one after another, in submission order; tasks with different keys run
 * concurrently. Each task runs on a virtual thread. A failing task is logged and does not block later tasks
 * of its key.
 */
public final class SerialPerKeyExecutor {

    private static final Logger log = LoggerFactory.getLogger(SerialPerKeyExecutor.class);
    private static final CompletableFuture<Void> DONE = CompletableFuture.completedFuture(null);

    private final String name;
    private final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();
    private final ConcurrentHashMap<Object, CompletableFuture<Void>> tails = new ConcurrentHashMap<>();

    public SerialPerKeyExecutor(String name) {
        this.name = name;
    }

    public void submit(Object key, Runnable task) {
        CompletableFuture<Void> next = tails.compute(key, (sameKey, tail) ->
                (Objects.isNull(tail) ? DONE : tail).thenRunAsync(() -> runLogged(key, task), threads));
        next.whenComplete((ignored, failure) -> tails.remove(key, next));
    }

    private void runLogged(Object key, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException failure) {
            log.error("{}: task for {} failed", name, key, failure);
        }
    }
}
