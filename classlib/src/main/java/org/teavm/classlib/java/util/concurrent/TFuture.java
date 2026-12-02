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

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public interface TFuture<V> {
    boolean cancel(boolean mayInterruptIfRunning);

    boolean isCancelled();

    boolean isDone();

    V get() throws InterruptedException, ExecutionException;

    V get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException;

    enum State {
        RUNNING, SUCCESS, FAILED, CANCELLED
    }

    default State state() {
        if (!isDone()) {
            return State.RUNNING;
        }
        if (isCancelled()) {
            return State.CANCELLED;
        }
        try {
            completedResult();
            return State.SUCCESS;
        } catch (ExecutionException e) {
            return State.FAILED;
        }
    }

    default V resultNow() {
        if (!isDone() || isCancelled()) {
            throw new IllegalStateException();
        }
        try {
            return completedResult();
        } catch (ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }

    default Throwable exceptionNow() {
        if (!isDone() || isCancelled()) {
            throw new IllegalStateException();
        }
        try {
            completedResult();
            throw new IllegalStateException();
        } catch (ExecutionException e) {
            return e.getCause();
        }
    }

    private V completedResult() throws ExecutionException {
        boolean interrupted = false;
        try {
            for (;;) {
                try {
                    return get();
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
