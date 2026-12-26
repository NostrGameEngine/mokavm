/*
 *  Copyright 2026 Nostr Game Engine contributors.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.teavm.classlib.java.util.concurrent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/** Cooperative workers. Idle fibers retire as soon as the queue empties. */
public class TThreadPoolExecutor implements TExecutorService {
    private final BlockingQueue<Runnable> queue;
    private final ThreadFactory factory;
    private final List<Thread> workers = new ArrayList<>();
    private final int parallelism;
    private boolean shutdown;

    public TThreadPoolExecutor(int core, int max, long keepAlive, TimeUnit unit, BlockingQueue<Runnable> queue) {
        this(core, max, keepAlive, unit, queue, TExecutors.defaultThreadFactory());
    }

    public TThreadPoolExecutor(int core, int max, long keepAlive, TimeUnit unit,
            BlockingQueue<Runnable> queue, ThreadFactory factory) {
        if (core < 0 || max < 1 || core > max || keepAlive < 0) {
            throw new IllegalArgumentException();
        }
        Objects.requireNonNull(unit);
        this.queue = Objects.requireNonNull(queue);
        this.factory = Objects.requireNonNull(factory);
        parallelism = Math.max(1, core);
    }

    @Override
    public synchronized void execute(Runnable task) {
        Objects.requireNonNull(task);
        if (shutdown || !queue.offer(task)) {
            throw new RejectedExecutionException();
        }
        if (workers.size() < parallelism) {
            Thread worker = factory.newThread(this::drain);
            if (worker == null) {
                queue.remove(task);
                throw new RejectedExecutionException();
            }
            workers.add(worker);
            worker.start();
        }
    }

    private void drain() {
        try {
            while (true) {
                Runnable next = queue.poll();
                if (next == null) {
                    return;
                }
                try {
                    next.run();
                    afterExecute(next, null);
                } catch (RuntimeException | Error failure) {
                    afterExecute(next, failure);
                    Thread current = Thread.currentThread();
                    current.getUncaughtExceptionHandler().uncaughtException(current, failure);
                }
                Thread.yield();
            }
        } finally {
            synchronized (this) {
                workers.remove(Thread.currentThread());
                notifyAll();
            }
        }
    }

    protected void afterExecute(Runnable task, Throwable failure) {
    }

    @Override
    public <V> Future<V> submit(Callable<V> task) {
        var future = new FutureTask<>(task);
        execute(future);
        return future;
    }

    @Override
    public <V> Future<V> submit(Runnable task, V result) {
        var future = new FutureTask<>(task, result);
        execute(future);
        return future;
    }

    @Override
    public Future<?> submit(Runnable task) {
        return submit(task, null);
    }

    @Override
    public synchronized void shutdown() {
        shutdown = true;
    }

    @Override
    public synchronized List<Runnable> shutdownNow() {
        shutdown = true;
        var pending = new ArrayList<Runnable>();
        queue.drainTo(pending);
        for (var worker : workers) {
            worker.interrupt();
        }
        return pending;
    }

    @Override
    public synchronized boolean isShutdown() {
        return shutdown;
    }

    @Override
    public synchronized boolean isTerminated() {
        return shutdown && workers.isEmpty();
    }

    @Override
    public synchronized boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        long start = System.currentTimeMillis();
        long remaining = unit.toMillis(timeout);
        while (!isTerminated() && remaining > 0) {
            wait(remaining);
            remaining = unit.toMillis(timeout) - (System.currentTimeMillis() - start);
        }
        return isTerminated();
    }
}
