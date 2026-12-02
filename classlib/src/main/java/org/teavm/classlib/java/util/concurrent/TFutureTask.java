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

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class TFutureTask<V> implements TRunnableFuture<V> {
    private Callable<V> callable;
    private State state = State.RUNNING;
    private Thread runner;
    private V result;
    private Throwable failure;

    public TFutureTask(Callable<V> callable) {
        this.callable = Objects.requireNonNull(callable);
    }

    public TFutureTask(Runnable runnable, V result) {
        Objects.requireNonNull(runnable);
        callable = () -> {
            runnable.run();
            return result;
        };
    }

    @Override
    public synchronized boolean isDone() {
        return state != State.RUNNING;
    }

    @Override
    public synchronized boolean isCancelled() {
        return state == State.CANCELLED;
    }

    @Override
    public synchronized State state() {
        return state;
    }

    @Override
    public synchronized V resultNow() {
        if (state != State.SUCCESS) {
            throw new IllegalStateException();
        }
        return result;
    }

    @Override
    public synchronized Throwable exceptionNow() {
        if (state != State.FAILED) {
            throw new IllegalStateException();
        }
        return failure;
    }

    @Override
    public boolean cancel(boolean mayInterruptIfRunning) {
        synchronized (this) {
            if (state != State.RUNNING) {
                return false;
            }
            if (mayInterruptIfRunning && runner != null) {
                runner.interrupt();
            }
            complete(State.CANCELLED);
        }
        done();
        return true;
    }

    @Override
    public synchronized V get() throws InterruptedException, ExecutionException {
        while (state == State.RUNNING) {
            wait();
        }
        return report();
    }

    @Override
    public synchronized V get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException,
            TimeoutException {
        long budget = unit.toNanos(timeout);
        long start = System.nanoTime();
        long remaining = budget;
        while (state == State.RUNNING) {
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            if (remaining <= 0) {
                throw new TimeoutException();
            }
            wait(remaining / 1_000_000L, (int) (remaining % 1_000_000L));
            remaining = budget - (System.nanoTime() - start);
        }
        return report();
    }

    private V report() throws ExecutionException {
        if (state == State.CANCELLED) {
            throw new CancellationException();
        }
        if (state == State.FAILED) {
            throw new ExecutionException(failure);
        }
        return result;
    }

    @Override
    public void run() {
        execute(false);
    }

    protected boolean runAndReset() {
        return execute(true);
    }

    private boolean execute(boolean reset) {
        Callable<V> task;
        synchronized (this) {
            if (state != State.RUNNING || runner != null) {
                return false;
            }
            runner = Thread.currentThread();
            task = callable;
        }
        try {
            V value;
            try {
                value = task.call();
            } catch (Throwable e) {
                setException(e);
                return false;
            }
            if (!reset) {
                set(value);
            }
        } finally {
            synchronized (this) {
                runner = null;
            }
        }
        return reset && !isDone();
    }

    protected void set(V value) {
        synchronized (this) {
            if (state != State.RUNNING) {
                return;
            }
            result = value;
            complete(State.SUCCESS);
        }
        done();
    }

    protected void setException(Throwable error) {
        synchronized (this) {
            if (state != State.RUNNING) {
                return;
            }
            failure = error;
            complete(State.FAILED);
        }
        done();
    }

    // Called with this monitor held. Release the captured work before waking waiters.
    private void complete(State completed) {
        state = completed;
        callable = null;
        notifyAll();
    }

    protected void done() {
    }
}
