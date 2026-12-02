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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.teavm.junit.AsyncEnabled;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
@AsyncEnabled
public class CountDownLatchTest {
    @Test
    public void releasePublishesAllWorkers() throws InterruptedException {
        var gate = new CountDownLatch(1);
        var done = new CountDownLatch(3);
        int[] values = new int[3];
        for (int i = 0; i < values.length; ++i) {
            final int lane = i;
            new Thread(() -> {
                try {
                    gate.await();
                    values[lane] = lane + 1;
                } catch (InterruptedException e) {
                    throw new AssertionError(e);
                } finally {
                    done.countDown();
                }
            }).start();
        }
        gate.countDown();
        done.await();
        done.countDown();
        assertEquals(0, done.getCount());
        assertEquals(6, values[0] + values[1] + values[2]);
    }

    @Test
    public void timeoutAndOpenGate() throws InterruptedException {
        assertThrows(IllegalArgumentException.class, () -> new CountDownLatch(-1));
        var gate = new CountDownLatch(1);
        assertFalse(gate.await(1, TimeUnit.MILLISECONDS));
        assertFalse(gate.await(Long.MIN_VALUE, TimeUnit.NANOSECONDS));
        gate.countDown();
        assertTrue(gate.await(0, TimeUnit.NANOSECONDS));
        assertTrue(gate.await(Long.MAX_VALUE, TimeUnit.DAYS));
    }

    @Test
    public void interruptTakesPrecedenceOnOpenGate() {
        var gate = new CountDownLatch(0);
        Thread.currentThread().interrupt();
        assertThrows(InterruptedException.class, gate::await);
        assertFalse(Thread.interrupted());
    }
}
