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
package org.teavm.classlib.java.lang.invoke;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.concurrent.atomic.AtomicIntegerFieldUpdater;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
public class IntVarHandleTest {
    public static class Item {
        public int flags;
        public volatile int state;
    }

    private static final VarHandle FLAGS;

    static {
        try {
            FLAGS = MethodHandles.lookup().findVarHandle(Item.class, "flags", int.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @Test
    public void updatesOnlyTheRequestedInstance() {
        Item first = new Item();
        Item second = new Item();
        first.flags = 3;
        Assertions.assertEquals(3, (int) FLAGS.getAndBitwiseOr(first, 6));
        Assertions.assertEquals(7, (int) FLAGS.getVolatile(first));
        Assertions.assertEquals(0, (int) FLAGS.getVolatile(second));
        Assertions.assertFalse(FLAGS.compareAndSet(first, 3, 0));
        Assertions.assertTrue(FLAGS.compareAndSet(first, 7, 4));
        Assertions.assertEquals(4, first.flags);
    }

    @Test
    public void sharesAFieldWithAnAtomicUpdater() throws ReflectiveOperationException {
        Item item = new Item();
        VarHandle state = MethodHandles.lookup().findVarHandle(Item.class, "state", int.class);
        AtomicIntegerFieldUpdater<Item> updater = AtomicIntegerFieldUpdater.newUpdater(Item.class, "state");
        state.setVolatile(item, 42);
        Assertions.assertEquals(42, updater.get(item));
        updater.set(item, 11);
        Assertions.assertEquals(11, (int) state.get(item));
    }

    @Test
    public void rejectsInvalidFieldsAndReceivers() {
        Assertions.assertThrows(NoSuchFieldException.class,
                () -> MethodHandles.lookup().findVarHandle(Item.class, "missing", int.class));
        Assertions.assertThrows(NullPointerException.class, () -> read(null));
        Assertions.assertThrows(ClassCastException.class, () -> read(new Object()));
    }

    private static int read(Object receiver) {
        return (int) FLAGS.getVolatile(receiver);
    }

    @Test
    public void preservesInitializerFailure() {
        Throwable cause = new IllegalStateException();
        ExceptionInInitializerError error = new ExceptionInInitializerError(cause);
        Assertions.assertEquals(cause, error.getCause());
        Assertions.assertEquals(cause, error.getException());
    }
}
