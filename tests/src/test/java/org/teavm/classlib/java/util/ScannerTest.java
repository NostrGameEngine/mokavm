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
package org.teavm.classlib.java.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Locale;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import org.teavm.junit.TeaVMProperties;
import org.teavm.junit.TeaVMProperty;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
@TeaVMProperties(@TeaVMProperty(key = "java.util.Locale.available", value = "en, en_US, it, it_IT"))
public class ScannerTest {
    @Test
    public void readsMaterialProperties() {
        try (var scanner = new Scanner("Kd 0.25 0.5 1.0\nNs 2.5e1\nd 0.75\nillum 0\n").useLocale(Locale.US)) {
            assertEquals("Kd", scanner.next());
            assertEquals(0.25f, scanner.nextFloat());
            assertEquals(0.5f, scanner.nextFloat());
            assertEquals(1f, scanner.nextFloat());
            assertEquals("Ns", scanner.next());
            assertEquals(25f, scanner.nextFloat());
            assertEquals("d", scanner.next());
            assertEquals(0.75f, scanner.nextFloat());
            assertEquals("illum", scanner.next());
            assertEquals(0, scanner.nextInt());
            assertFalse(scanner.hasNext());
        }
    }

    @Test
    public void readsLocalizedNumbersWithoutConsumingTheNextToken() {
        try (var scanner = new Scanner("-1.234,5 +0,25 -42 stop").useLocale(Locale.ITALY)) {
            assertTrue(scanner.hasNextFloat());
            assertEquals(-1234.5f, scanner.nextFloat());
            assertEquals(0.25f, scanner.nextFloat());
            assertTrue(scanner.hasNextInt());
            assertEquals(-42, scanner.nextInt());
            assertFalse(scanner.hasNextFloat());
            assertEquals("stop", scanner.next());
        }
    }
}
