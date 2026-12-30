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
package org.teavm.classlib.java.lang;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
public class MultiplyHighTest {
    @Test
    public void signedProductsIncludeCrossTermCarries() {
        Assertions.assertEquals(0, Math.multiplyHigh(-1L, -1L));
        Assertions.assertEquals(-1, Math.multiplyHigh(Long.MIN_VALUE, 1));
        Assertions.assertEquals(1L << 62, Math.multiplyHigh(Long.MIN_VALUE, Long.MIN_VALUE));
        Assertions.assertEquals(-(1L << 62), Math.multiplyHigh(Long.MIN_VALUE, Long.MAX_VALUE));
        Assertions.assertEquals((1L << 62) - 1, Math.multiplyHigh(Long.MAX_VALUE, Long.MAX_VALUE));
        Assertions.assertEquals(-1, Math.multiplyHigh(0xffffffffL, -0xffffffffL));
        Assertions.assertEquals(1, Math.multiplyHigh(0x100000001L, 0xffffffffL + 1));
    }
}
