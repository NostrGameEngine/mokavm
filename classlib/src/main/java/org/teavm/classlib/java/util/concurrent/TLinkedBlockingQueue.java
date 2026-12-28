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

import java.util.AbstractQueue;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * FIFO for cooperative threads. A single monitor guards both capacity and contents.
 */
public class TLinkedBlockingQueue<E> extends AbstractQueue<E> implements BlockingQueue<E> {
    private final LinkedList<E> entries = new LinkedList<>();
    private final int capacity;

    public TLinkedBlockingQueue() {
        this(Integer.MAX_VALUE);
    }

    public TLinkedBlockingQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Non-positive capacity");
        }
        this.capacity = capacity;
    }

    public TLinkedBlockingQueue(Collection<? extends E> elements) {
        this();
        addAll(elements);
    }

    @Override
    public synchronized int size() {
        return entries.size();
    }

    @Override
    public synchronized int remainingCapacity() {
        return capacity - entries.size();
    }

    @Override
    public synchronized E peek() {
        return entries.peek();
    }

    @Override
    public synchronized boolean offer(E element) {
        Objects.requireNonNull(element);
        if (entries.size() == capacity) {
            return false;
        }
        entries.add(element);
        notifyAll();
        return true;
    }

    @Override
    public synchronized E poll() {
        E result = entries.poll();
        if (result != null) {
            notifyAll();
        }
        return result;
    }

    private void checkInterrupted() throws InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
    }

    @Override
    public synchronized void put(E element) throws InterruptedException {
        checkInterrupted();
        while (!offer(element)) {
            wait();
        }
    }

    @Override
    public synchronized E take() throws InterruptedException {
        checkInterrupted();
        while (entries.isEmpty()) {
            wait();
        }
        return poll();
    }

    private boolean awaitChange(boolean full, long timeout, TimeUnit unit) throws InterruptedException {
        checkInterrupted();
        long start = System.nanoTime();
        long duration = unit.toNanos(timeout);
        long remaining = duration;
        while (full ? entries.size() == capacity : entries.isEmpty()) {
            if (remaining <= 0) {
                return false;
            }
            wait(Math.max(1L, remaining / 1_000_000));
            remaining = duration - (System.nanoTime() - start);
        }
        return true;
    }

    @Override
    public synchronized boolean offer(E element, long timeout, TimeUnit unit) throws InterruptedException {
        Objects.requireNonNull(element);
        return awaitChange(true, timeout, unit) && offer(element);
    }

    @Override
    public synchronized E poll(long timeout, TimeUnit unit) throws InterruptedException {
        return awaitChange(false, timeout, unit) ? poll() : null;
    }

    @Override
    public synchronized boolean remove(Object element) {
        if (!entries.remove(element)) {
            return false;
        }
        notifyAll();
        return true;
    }

    @Override
    public synchronized void clear() {
        entries.clear();
        notifyAll();
    }

    @Override
    public synchronized Iterator<E> iterator() {
        Iterator<E> snapshot = new ArrayList<>(entries).iterator();
        return new Iterator<E>() {
            private E current;

            @Override
            public boolean hasNext() {
                return snapshot.hasNext();
            }

            @Override
            public E next() {
                current = snapshot.next();
                return current;
            }

            @Override
            public void remove() {
                if (current == null) {
                    throw new IllegalStateException();
                }
                TLinkedBlockingQueue.this.remove(current);
                current = null;
            }
        };
    }

    @Override
    public int drainTo(Collection<? super E> destination) {
        return drainTo(destination, Integer.MAX_VALUE);
    }

    @Override
    public synchronized int drainTo(Collection<? super E> destination, int limit) {
        Objects.requireNonNull(destination);
        if (destination == this) {
            throw new IllegalArgumentException("Cannot drain a queue into itself");
        }
        int count = 0;
        while (count < limit && !entries.isEmpty()) {
            destination.add(entries.peek());
            poll();
            count++;
        }
        return count;
    }
}
