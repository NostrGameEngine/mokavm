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

import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.teavm.junit.AsyncEnabled;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
@AsyncEnabled
public class SemaphoreTest {
    @Test
    public void spinsAndWaitsForAnotherWorker() throws InterruptedException {
        Semaphore gate = new Semaphore(0);
        AtomicBoolean ready = new AtomicBoolean();
        Thread worker = new Thread(() -> {
            ready.set(true);
            gate.release(2);
        });
        worker.start();
        while (!ready.get()) {
            Thread.onSpinWait();
        }
        gate.acquire(2);
        worker.join();
        Assertions.assertEquals(0, gate.availablePermits());
    }

    @Test
    public void wakesBlockedAcquirer() throws InterruptedException {
        Semaphore gate = new Semaphore(0);
        new Thread(gate::release).start();
        gate.acquire();
        Assertions.assertFalse(gate.tryAcquire());
    }

    @Test
    public void countsPermitsWithoutOverflow() {
        Semaphore gate = new Semaphore(-1);
        Assertions.assertFalse(gate.tryAcquire());
        Assertions.assertEquals(-1, gate.drainPermits());
        gate.release(3);
        Assertions.assertTrue(gate.tryAcquire(2));
        Assertions.assertEquals(1, gate.drainPermits());
        Assertions.assertThrows(IllegalArgumentException.class, () -> gate.release(-1));
        gate.release(Integer.MAX_VALUE);
        Assertions.assertThrows(Error.class, gate::release);
    }
}
