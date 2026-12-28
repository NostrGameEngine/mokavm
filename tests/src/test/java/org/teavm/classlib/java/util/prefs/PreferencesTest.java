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
package org.teavm.classlib.java.util.prefs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import org.junit.jupiter.api.Test;
import org.teavm.junit.TeaVMTest;

@TeaVMTest
public class PreferencesTest {
    @Test
    public void syncTypedSettings() throws BackingStoreException {
        Preferences root = Preferences.userRoot().node("mokavm-test-" + System.nanoTime());
        try {
            Preferences settings = root.node("game/settings");
            settings.putBoolean("audio", true);
            settings.putInt("samples", 4);
            settings.putFloat("gain", 0.25f);
            settings.put("name", "Venezia = città");
            root.flush();
            settings.sync();
            assertEquals(4, settings.keys().length);
            assertTrue(settings.getBoolean("audio", false));
            assertEquals(4, settings.getInt("samples", 1));
            assertEquals(0.25f, settings.getFloat("gain", 0f));
            assertEquals("Venezia = città", settings.get("name", null));
            assertEquals(5, settings.getInt("name", 5));
            settings.clear();
            settings.sync();
            assertEquals(0, settings.keys().length);
        } finally {
            root.removeNode();
        }
    }
}
