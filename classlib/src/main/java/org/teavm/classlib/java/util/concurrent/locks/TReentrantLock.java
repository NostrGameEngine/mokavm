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
package org.teavm.classlib.java.util.concurrent.locks;

public class TReentrantLock {
    private Thread owner;
    private int holds;

    public TReentrantLock() {
    }

    public TReentrantLock(boolean fair) {
        // Green threads are scheduled by the host event loop.
    }

    public synchronized boolean tryLock() {
        if (owner != null && !isHeldByCurrentThread()) {
            return false;
        }
        owner = Thread.currentThread();
        holds++;
        return true;
    }

    public synchronized void lock() {
        boolean interrupted = false;
        while (!tryLock()) {
            try {
                wait();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    public synchronized void lockInterruptibly() throws InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
        while (!tryLock()) {
            wait();
        }
    }

    public synchronized void unlock() {
        checkOwner();
        if (--holds == 0) {
            owner = null;
            notifyAll();
        }
    }

    public synchronized boolean isHeldByCurrentThread() {
        return owner == Thread.currentThread();
    }

    public synchronized int getHoldCount() {
        return isHeldByCurrentThread() ? holds : 0;
    }

    public synchronized boolean isLocked() {
        return owner != null;
    }

    private void checkOwner() {
        if (!isHeldByCurrentThread()) {
            throw new IllegalMonitorStateException();
        }
    }

    public TCondition newCondition() {
        return new LockCondition();
    }

    private class LockCondition implements TCondition {
        private final java.util.List<Object> waiters = new java.util.ArrayList<>();

        @Override
        public void await() throws InterruptedException {
            waitForSignal(-1);
        }

        @Override
        public boolean await(long timeout, java.util.concurrent.TimeUnit unit) throws InterruptedException {
            return waitForSignal(timeout <= 0 ? 0 : Math.max(1, unit.toMillis(timeout)));
        }

        private boolean waitForSignal(long millis) throws InterruptedException {
            checkOwner();
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            var token = new Object();
            int depth = holds;
            synchronized (this) {
                waiters.add(token);
                for (int i = 0; i < depth; i++) {
                    unlock();
                }
            }
            try {
                synchronized (this) {
                    long start = System.currentTimeMillis();
                    long remaining = millis;
                    while (waiters.contains(token) && remaining != 0) {
                        wait(Math.max(0, remaining));
                        if (millis > 0) {
                            remaining = Math.max(0, millis - (System.currentTimeMillis() - start));
                        }
                    }
                    return !waiters.contains(token);
                }
            } finally {
                synchronized (this) {
                    waiters.remove(token);
                }
                for (int i = 0; i < depth; i++) {
                    lock();
                }
            }
        }

        @Override
        public synchronized void signal() {
            checkOwner();
            if (!waiters.isEmpty()) {
                waiters.remove(0);
                notifyAll();
            }
        }

        @Override
        public synchronized void signalAll() {
            checkOwner();
            waiters.clear();
            notifyAll();
        }
    }
}
