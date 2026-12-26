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

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public final class TExecutors {
    private TExecutors() {
    }

    public static TExecutorService newFixedThreadPool(int size, ThreadFactory factory) {
        return new TThreadPoolExecutor(size, size, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), factory);
    }

    public static TExecutorService newFixedThreadPool(int size) {
        return newFixedThreadPool(size, defaultThreadFactory());
    }

    public static TExecutorService newSingleThreadExecutor() {
        return newFixedThreadPool(1);
    }

    public static TExecutorService newSingleThreadExecutor(ThreadFactory factory) {
        return newFixedThreadPool(1, factory);
    }

    public static ThreadFactory defaultThreadFactory() {
        return Thread::new;
    }
}
