/*
 *  Copyright 2026 MokaVM contributors.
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.teavm.junit.AsyncEnabled;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
public class LinkedBlockingQueueTest {
    @Test
    public void fifoAndCapacity() {
        LinkedBlockingQueue<Integer> queue = new LinkedBlockingQueue<>(List.of(1, 2, 3));
        List<Integer> values = new ArrayList<>();
        assertEquals(2, queue.drainTo(values, 2));
        assertEquals(List.of(1, 2), values);
        assertEquals(3, queue.remove().intValue());
        assertEquals(Integer.MAX_VALUE, queue.remainingCapacity());
    }

    @Test
    @AsyncEnabled
    public void boundedQueueWakesProducer() throws InterruptedException {
        LinkedBlockingQueue<String> queue = new LinkedBlockingQueue<>(1);
        assertTrue(queue.offer("first"));
        assertFalse(queue.offer("timeout", 5, TimeUnit.MILLISECONDS));
        new Thread(() -> {
            try {
                queue.put("second");
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }).start();
        Thread.sleep(10);
        assertEquals("first", queue.take());
        assertEquals("second", queue.poll(2, TimeUnit.SECONDS));
        assertNull(queue.poll(5, TimeUnit.MILLISECONDS));
    }
}
