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
package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.ReadableByteChannel;
import java.util.Objects;

public final class TChannels {
    private TChannels() {
    }

    public static ReadableByteChannel newChannel(InputStream stream) {
        Objects.requireNonNull(stream);
        return new ReadableByteChannel() {
            private boolean open = true;

            @Override
            public boolean isOpen() {
                return open;
            }

            @Override
            public void close() throws IOException {
                if (open) {
                    open = false;
                    stream.close();
                }
            }

            @Override
            public int read(ByteBuffer target) throws IOException {
                if (!open) {
                    throw new ClosedChannelException();
                }
                if (!target.hasRemaining()) {
                    return 0;
                }
                var buffer = new byte[Math.min(8192, target.remaining())];
                int count = stream.read(buffer);
                if (count > 0) {
                    target.put(buffer, 0, count);
                }
                return count;
            }
        };
    }
}
