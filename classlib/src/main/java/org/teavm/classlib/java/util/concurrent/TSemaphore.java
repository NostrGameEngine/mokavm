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

/**
 * Counting semaphore for the cooperative scheduler. Waiters recheck the count because
 * multiple acquisitions with different permit requirements may be pending.
 */
public class TSemaphore {
    private int permits;

    public TSemaphore(int permits) {
        this.permits = permits;
    }

    public void acquire() throws InterruptedException {
        acquire(1);
    }

    public synchronized void acquire(int count) throws InterruptedException {
        checkCount(count);
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
        while (permits < count) {
            wait();
        }
        permits -= count;
    }

    public boolean tryAcquire() {
        return tryAcquire(1);
    }

    public synchronized boolean tryAcquire(int count) {
        checkCount(count);
        if (permits < count) {
            return false;
        }
        permits -= count;
        return true;
    }

    public void release() {
        release(1);
    }

    public synchronized void release(int count) {
        checkCount(count);
        if (permits > Integer.MAX_VALUE - count) {
            throw new Error("Maximum permit count exceeded");
        }
        permits += count;
        notifyAll();
    }

    public synchronized int availablePermits() {
        return permits;
    }

    public synchronized int drainPermits() {
        int previous = permits;
        permits = 0;
        return previous;
    }

    private static void checkCount(int count) {
        if (count < 0) {
            throw new IllegalArgumentException();
        }
    }
}
