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

import java.util.AbstractQueue;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Iterator;
import java.util.Queue;

public class TConcurrentLinkedQueue<E> extends AbstractQueue<E> {
    private final Queue<E> entries = new ArrayDeque<>();

    public TConcurrentLinkedQueue() {
    }

    public TConcurrentLinkedQueue(Collection<? extends E> items) {
        entries.addAll(items);
    }

    @Override
    public boolean offer(E item) {
        return entries.offer(item);
    }

    @Override
    public E poll() {
        return entries.poll();
    }

    @Override
    public E peek() {
        return entries.peek();
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public Iterator<E> iterator() {
        return entries.iterator();
    }
}
