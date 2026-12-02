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

public class TCountDownLatch {
    private int count;

    public TCountDownLatch(int count) {
        if (count < 0) {
            throw new IllegalArgumentException();
        }
        this.count = count;
    }

    public synchronized void await() throws InterruptedException {
        checkInterrupted();
        while (count != 0) {
            wait();
        }
    }

    public synchronized boolean await(long timeout, TTimeUnit unit) throws InterruptedException {
        long remaining = unit.toNanos(timeout);
        checkInterrupted();
        long start = System.nanoTime();
        long budget = remaining;
        while (count != 0) {
            if (remaining <= 0) {
                return false;
            }
            wait(remaining / 1_000_000L, (int) (remaining % 1_000_000L));
            remaining = budget - (System.nanoTime() - start);
        }
        return true;
    }

    private static void checkInterrupted() throws InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
    }

    public synchronized void countDown() {
        if (count > 0 && --count == 0) {
            notifyAll();
        }
    }

    public synchronized long getCount() {
        return count;
    }

    @Override
    public String toString() {
        return super.toString() + "[Count = " + getCount() + "]";
    }
}
