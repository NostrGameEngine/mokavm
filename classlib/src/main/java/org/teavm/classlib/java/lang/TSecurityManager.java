/*
 *  Copyright 2022 ulugbek.abdullaev.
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

import java.util.ArrayList;
public class TSecurityManager {

    public TSecurityManager() {
    }

    /** Best-effort caller information for legacy diagnostics on AOT targets. */
    protected Class<?>[] getClassContext() {
        var classes = new ArrayList<Class<?>>();
        for (var frame : Thread.currentThread().getStackTrace()) {
            try {
                classes.add(Class.forName(frame.getClassName(), false, ClassLoader.getSystemClassLoader()));
            } catch (ClassNotFoundException e) {
                // Inlined and native frames may not have runtime class metadata.
            }
        }
        return classes.toArray(new Class<?>[0]);
    }
}
