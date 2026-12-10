/*
 *  Copyright 2026 TeaVM Contributors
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
package org.teavm.classlib.java.util.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
public class LoggerTest {
    @Test
    public void inheritsLevelUntilOverridden() {
        var parent = Logger.getLogger("teavm.tests.log.level");
        var child = Logger.getLogger("teavm.tests.log.level.child");
        assertNull(child.getLevel());
        assertFalse(child.isLoggable(Level.FINE));
        parent.setLevel(Level.FINE);
        assertTrue(child.isLoggable(Level.FINE));
        child.setLevel(Level.OFF);
        assertFalse(child.isLoggable(Level.SEVERE));
        child.setLevel(null);
        assertTrue(child.isLoggable(Level.FINE));
    }

    @Test
    public void disabledSuppliersAreNotEvaluated() {
        var logger = Logger.getAnonymousLogger();
        logger.setLevel(Level.WARNING);
        var calls = new AtomicInteger();
        logger.finest(() -> "Unexpected " + calls.incrementAndGet());
        logger.log(Level.FINE, () -> "Unexpected " + calls.incrementAndGet());
        logger.logp(Level.FINE, "LoggerTest", "disabledSuppliersAreNotEvaluated",
                () -> "Unexpected " + calls.incrementAndGet());
        assertEquals(0, calls.get());
        logger.warning(() -> "Expected " + calls.incrementAndGet());
        assertEquals(1, calls.get());
    }
}
