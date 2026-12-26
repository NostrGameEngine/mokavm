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

import java.util.concurrent.Callable;
import java.util.concurrent.Delayed;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class TScheduledThreadPoolExecutor extends TThreadPoolExecutor {
    public TScheduledThreadPoolExecutor(int size) {
        super(size, Integer.MAX_VALUE, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
    }

    public ScheduledFuture<?> schedule(Runnable action, long delay, TimeUnit unit) {
        return schedule(() -> {
            action.run();
            return null;
        }, delay, unit);
    }

    public <V> ScheduledFuture<V> schedule(Callable<V> action, long delay, TimeUnit unit) {
        var task = new ScheduledTask<>(action, unit.toMillis(delay));
        if (delay <= 0) {
            execute(task);
        } else {
            if (isShutdown()) {
                throw new java.util.concurrent.RejectedExecutionException();
            }
            new Thread(() -> {
                try {
                    Thread.sleep(unit.toMillis(delay));
                    if (!task.isCancelled()) {
                        execute(task);
                    }
                } catch (InterruptedException | java.util.concurrent.RejectedExecutionException e) {
                    task.cancel(false);
                }
            }).start();
        }
        return task;
    }

    private static class ScheduledTask<V> extends FutureTask<V> implements ScheduledFuture<V> {
        private final long deadline;

        ScheduledTask(Callable<V> action, long delay) {
            super(action);
            deadline = System.currentTimeMillis() + delay;
        }

        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(deadline - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
        }

        @Override
        public int compareTo(Delayed other) {
            return Long.compare(getDelay(TimeUnit.MILLISECONDS), other.getDelay(TimeUnit.MILLISECONDS));
        }
    }
}
