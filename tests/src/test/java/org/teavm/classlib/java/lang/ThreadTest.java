/*
 *  Copyright 2015 Alexey Andreev.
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
package org.teavm.classlib.java.lang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.teavm.junit.AsyncEnabled;
import org.teavm.junit.EachTestCompiledSeparately;
import org.teavm.junit.TeaVMTest;

@AsyncEnabled
@TeaVMTest
@EachTestCompiledSeparately
public class ThreadTest {
    @Test
    public void waitTimeoutAndNotifyAllWorkerLoop() throws InterruptedException {
        java.util.LinkedList<Runnable> tasks = new java.util.LinkedList<>();
        boolean[] running = { true };
        AtomicInteger executed = new AtomicInteger();
        Thread worker = new Thread(() -> {
            while (running[0]) {
                Runnable task = null;
                synchronized (tasks) {
                    if (tasks.isEmpty()) {
                        try {
                            tasks.wait(50);
                        } catch (InterruptedException e) {
                            break;
                        }
                        continue;
                    }
                    task = tasks.removeFirst();
                }
                if (task != null) {
                    task.run();
                }
            }
        });
        worker.setDaemon(true);
        worker.start();

        // Let worker hit wait(50) timeout at least twice before notifying
        Thread.sleep(130);

        for (int i = 0; i < 3; i++) {
            new Thread(() -> {
                synchronized (tasks) {
                    tasks.add(executed::incrementAndGet);
                    tasks.notifyAll();
                }
            }).start();
            Thread.sleep(30);
        }

        long deadline = System.currentTimeMillis() + 1500;
        while (executed.get() < 3 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        running[0] = false;
        assertEquals(3, executed.get(), "Worker loop must execute tasks after wait(timeout) and notifyAll()");
    }

    static class TestExecutorThread {
        private final java.util.LinkedList<Runnable> tasks = new java.util.LinkedList<>();
        private volatile boolean running;

        public void start() {
            if (running) {
                return;
            }
            running = true;
            Thread t = new Thread(() -> {
                while (running) {
                    Runnable task = null;
                    synchronized (tasks) {
                        if (tasks.isEmpty()) {
                            try {
                                tasks.wait(100);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                            continue;
                        }
                        if (!tasks.isEmpty()) {
                            task = tasks.removeFirst();
                        }
                    }
                    try {
                        if (task != null) {
                            task.run();
                        }
                    } catch (Throwable e) {
                        e.printStackTrace();
                    }
                }
            });
            t.start();
        }

        public void execute(Runnable command) {
            Thread t = new Thread(() -> {
                synchronized (tasks) {
                    tasks.add(command);
                    tasks.notifyAll();
                }
            });
            t.start();
        }

        public void close() {
            running = false;
        }
    }

    @Test
    public void scheduledExecutorExactPattern() throws InterruptedException {
        TestExecutorThread exec = new TestExecutorThread();
        exec.start();
        AtomicInteger executed = new AtomicInteger();
        // Immediate execute (before first 100ms timeout)
        exec.execute(executed::incrementAndGet);
        Thread.sleep(150);
        // After 100ms timeout
        exec.execute(executed::incrementAndGet);
        exec.execute(executed::incrementAndGet);
        long deadline = System.currentTimeMillis() + 2000;
        while (executed.get() < 3 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        exec.close();
        assertEquals(3, executed.get(), "ExecutorThread must run all 3 tasks");
    }

    @Test
    public void waitTimeoutWithAsyncQueueReachable() throws InterruptedException {
        java.util.concurrent.ArrayBlockingQueue<String> blockingQueue =
                new java.util.concurrent.ArrayBlockingQueue<>(2);
        blockingQueue.put("seed");
        assertEquals("seed", blockingQueue.take());

        TestExecutorThread exec = new TestExecutorThread();
        exec.start();
        AtomicInteger executed = new AtomicInteger();
        Thread.sleep(150);
        exec.execute(executed::incrementAndGet);
        exec.execute(executed::incrementAndGet);
        long deadline = System.currentTimeMillis() + 2000;
        while (executed.get() < 2 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        exec.close();
        assertEquals(2, executed.get(),
                "wait(timeout) and monitorEnterWait must work when ArrayBlockingQueue is reachable");
    }

    @Test
    public void nonAsyncSynchronizedContendsWithSuspendingHolder() throws InterruptedException {
        Object lock = new Object();
        AtomicInteger entered = new AtomicInteger();
        Thread contender = new Thread(() -> {
            synchronized (lock) {
                entered.incrementAndGet();
            }
        });
        synchronized (lock) {
            contender.start();
            Thread.sleep(80);
            assertEquals(0, entered.get());
        }
        contender.join(2000);
        assertEquals(1, entered.get(), "Non-async synchronized block must suspend instead of throwing");
    }

    @Test
    public void waitTimeoutThenSingleNotify() throws InterruptedException {
        Object lock = new Object();
        AtomicInteger wokeByNotify = new AtomicInteger();
        Thread waiter = new Thread(() -> {
            synchronized (lock) {
                try {
                    // First wait times out, leaving an expired listener if not cleaned up
                    lock.wait(30);
                    // Second wait blocks until single notify()
                    lock.wait(5000);
                    wokeByNotify.incrementAndGet();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        });
        waiter.setDaemon(true);
        waiter.start();
        Thread.sleep(120);
        synchronized (lock) {
            lock.notify();
        }
        waiter.join(1500);
        assertEquals(1, wokeByNotify.get(), "Single notify() must wake waiter after earlier timed-out wait()");
    }

    @Test
    public void monitorHandoffRetainsAllWaitingThreads() throws InterruptedException {
        Object gate = new Object();
        List<Integer> completed = new ArrayList<>();
        var attempted = new AtomicInteger();
        Thread[] waiters = new Thread[6];
        synchronized (gate) {
            for (int i = 0; i < waiters.length; i++) {
                final int number = i;
                waiters[i] = new Thread(() -> {
                    attempted.incrementAndGet();
                    synchronized (gate) {
                        Thread.yield();
                        completed.add(number);
                    }
                });
                waiters[i].setDaemon(true);
                waiters[i].start();
            }
            long deadline = System.currentTimeMillis() + 2000;
            while (attempted.get() < waiters.length && System.currentTimeMillis() < deadline) {
                Thread.sleep(1);
            }
            assertEquals(waiters.length, attempted.get());
            Thread.sleep(20);
        }
        for (Thread waiter : waiters) {
            waiter.join(200);
        }
        assertEquals(waiters.length, completed.size(), "Every queued monitor waiter must be resumed");
    }

    @Test
    public void priorityIsInheritedAndValidated() {
        Thread current = Thread.currentThread();
        int previous = current.getPriority();
        try {
            current.setPriority(7);
            assertEquals(7, new Thread().getPriority());
            for (int priority : new int[] {0, 11}) {
                try {
                    current.setPriority(priority);
                    fail("Invalid thread priority accepted");
                } catch (IllegalArgumentException expected) {
                    assertEquals(7, current.getPriority());
                }
            }
        } finally {
            current.setPriority(previous);
        }
    }

    @Test
    public void sleeps() throws InterruptedException {
        long start = System.currentTimeMillis();
        Thread.sleep(100);
        long duration = System.currentTimeMillis() - start;
        assertTrue(duration >= 100, "Thread.sleep did not wait enough: " + duration);
    }

    @Test
    public void sleepInterrupted() {
        long start = System.currentTimeMillis();
        var mainThread = Thread.currentThread();
        new Thread(() -> {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                // ok
            }
            mainThread.interrupt();
        }).start();
        try {
            Thread.sleep(5000);
            fail("Exception expected");
        } catch (InterruptedException e) {
            long end = System.currentTimeMillis();
            assertEquals(Thread.currentThread(), mainThread);
            assertFalse(mainThread.isInterrupted());
            assertTrue(end - start < 5000, "Wait time " + (end - start));
        }
    }

    @Test
    public void sleepAfterInterruptedSleep() throws InterruptedException {
        var mainThread = Thread.currentThread();
        new Thread(() -> {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                // ok
            }
            mainThread.interrupt();
        }).start();
        try {
            Thread.sleep(5000);
            fail("Exception expected");
        } catch (InterruptedException e) {
            // expected
        }
        // A later suspension on the same thread must not throw the earlier exception again.
        long start = System.currentTimeMillis();
        Thread.sleep(20);
        assertTrue(System.currentTimeMillis() - start >= 20);
    }

    @Test
    public void interruptReachesHandlerInstalledByPreviousHandler() {
        TThread thread = TThread.currentThread();
        var previousHandler = thread.interruptHandler;
        boolean previouslyInterrupted = thread.isInterrupted();
        int[] calls = new int[2];
        try {
            thread.interruptHandler = () -> {
                calls[0]++;
                // A callback can start another interruptible operation before returning to interrupt().
                thread.interruptHandler = () -> calls[1]++;
            };
            thread.interrupt();
            thread.interrupt();
            assertEquals(1, calls[0]);
            assertEquals(1, calls[1]);
            assertTrue(thread.isInterrupted());
        } finally {
            thread.interruptHandler = null;
            if (previouslyInterrupted) {
                thread.interrupt();
            } else {
                TThread.interrupted();
            }
            thread.interruptHandler = previousHandler;
        }
    }

    @Test
    public void catchesAsyncException() {
        try {
            throwException();
            fail("Exception should have been thrown");
        } catch (IllegalStateException e) {
            // all is ok
        }
    }


    private void throwException() {
        Thread.yield();
        throw new IllegalStateException();
    }

    @Test
    public void asyncVirtualCallsSupported() {
        List<A> alist = new ArrayList<>();
        alist.add(new A() {
            @Override int foo() {
                return 3;
            }
        });
        alist.add(new A() {
            @Override int foo() {
                Thread.yield();
                return 5;
            }
        });
        int sum = 0;
        for (A a : alist) {
            sum += a.foo();
        }
        assertEquals(8, sum);
    }
    
    @Test
    public void join() throws InterruptedException {
        var runnable = new Runnable() {
            boolean finished;
            
            @Override
            public void run() {
                try {
                    Thread.sleep(750);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                finished = true;
            }
        };
        var other = new Thread(runnable);
        other.start();
        Thread.sleep(150);
        assertFalse(runnable.finished);
        other.join();
        assertTrue(runnable.finished);
    }

    @Test
    public void joinAlreadyFinished() throws InterruptedException {
        var runnable = new Runnable() {
            boolean finished;

            @Override
            public void run() {
                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                finished = true;
            }
        };
        var other = new Thread(runnable);
        other.start();
        Thread.sleep(750);
        assertTrue(runnable.finished);
        other.join();
        assertTrue(runnable.finished);
    }

    abstract class A {
        abstract int foo();
    }
}
