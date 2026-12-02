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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.teavm.junit.AsyncEnabled;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
@AsyncEnabled
public class FutureTaskTest {
    @Test
    public void multipleWorkersRunCallableOnce() throws Exception {
        var calls = new AtomicInteger();
        var task = new FutureTask<>(calls::incrementAndGet);
        var first = new Thread(task);
        var second = new Thread(task);
        first.start();
        second.start();
        assertEquals(1, task.get(5, TimeUnit.SECONDS).intValue());
        first.join();
        second.join();
        assertEquals(1, calls.get());
        assertTrue(task.isDone());
        assertFalse(task.cancel(false));
    }

    @Test
    public void cancelInterruptsWorker() throws Exception {
        var entered = new CountDownLatch(1);
        var interrupted = new CountDownLatch(1);
        var wait = new CountDownLatch(1);
        var task = new FutureTask<>(() -> {
            entered.countDown();
            try {
                wait.await();
            } catch (InterruptedException e) {
                interrupted.countDown();
            }
            return 7;
        });
        var thread = new Thread(task);
        thread.start();
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            assertTrue(task.cancel(true));
            assertTrue(interrupted.await(5, TimeUnit.SECONDS));
            assertTrue(task.isCancelled());
            assertThrows(CancellationException.class, task::get);
        } finally {
            wait.countDown();
            thread.join();
        }
    }

    @Test
    public void timeoutAndFailedResult() {
        var cause = new IllegalStateException("failed");
        var task = new FutureTask<Integer>(() -> {
            throw cause;
        });
        assertThrows(TimeoutException.class, () -> task.get(0, TimeUnit.MILLISECONDS));
        task.run();
        assertSame(cause, assertThrows(ExecutionException.class, task::get).getCause());
    }
}
