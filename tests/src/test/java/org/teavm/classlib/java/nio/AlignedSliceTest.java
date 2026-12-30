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
package org.teavm.classlib.java.nio;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
public class AlignedSliceTest {
    @Test
    public void alignsDirectViewsAndSharesStorage() {
        ByteBuffer buffer = ByteBuffer.allocateDirect(160).order(ByteOrder.LITTLE_ENDIAN);
        buffer.position(3).mark().limit(151);
        ByteBuffer slice = buffer.alignedSlice(32);
        int start = 3 + ((-buffer.alignmentOffset(3, 32)) & 31);
        Assertions.assertEquals(151 - buffer.alignmentOffset(151, 32) - start, slice.capacity());
        Assertions.assertEquals(0, slice.alignmentOffset(0, 32));
        Assertions.assertEquals(ByteOrder.BIG_ENDIAN, slice.order());
        Assertions.assertTrue(slice.isDirect());
        slice.put(0, (byte) 42);
        Assertions.assertEquals(42, buffer.get(start));
        Assertions.assertEquals(3, buffer.reset().position());
        Assertions.assertEquals(151, buffer.limit());
    }

    @Test
    public void respectsArrayOffsetsAndEmptyRanges() {
        ByteBuffer heap = ByteBuffer.wrap(new byte[24], 3, 18).slice();
        heap.position(1);
        Assertions.assertEquals(4, heap.alignedSlice(1).arrayOffset());
        Assertions.assertEquals(17, heap.alignedSlice(1).capacity());

        ByteBuffer base = ByteBuffer.allocateDirect(40).alignedSlice(8);
        ByteBuffer view = base.position(3).limit(21).slice();
        Assertions.assertEquals(3, view.alignmentOffset(0, 8));
        view.position(1);
        Assertions.assertEquals(8, view.alignedSlice(8).capacity());
        Assertions.assertTrue(view.asReadOnlyBuffer().alignedSlice(4).isReadOnly());
        Assertions.assertEquals(0, view.limit(2).alignedSlice(8).remaining());
        Assertions.assertThrows(IllegalArgumentException.class, () -> view.alignedSlice(3));
        Assertions.assertThrows(IllegalArgumentException.class, () -> view.alignmentOffset(-1, 4));
    }
}
