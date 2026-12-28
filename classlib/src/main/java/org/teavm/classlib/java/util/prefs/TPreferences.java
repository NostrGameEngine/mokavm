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

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/**
 * File-backed preferences for applications with an explicit sync or flush point.
 * Each node owns one file on the active virtual file system.
 */
public class TPreferences {
    private static final TPreferences USER = new TPreferences(null, "user");
    private static final TPreferences SYSTEM = new TPreferences(null, "system");

    private final Map<String, TPreferences> children = new HashMap<>();
    private final TPreferences parent;
    private final String name;
    private final File file;
    private Properties values;
    private boolean dirty;
    private boolean removed;

    private TPreferences(TPreferences parent, String name) {
        this.parent = parent;
        this.name = parent == null ? "" : name;
        File directory = parent == null
                ? new File(System.getProperty("user.home", "/"), ".java/prefs/" + name)
                : new File(parent.file.getParentFile(), encode(name));
        file = new File(directory, "values.properties");
    }

    private static String encode(String name) {
        // Keep path separators, dot segments and reserved file names out of the store.
        StringBuilder result = new StringBuilder("n");
        for (int i = 0; i < name.length(); i++) {
            result.append(Integer.toHexString(name.charAt(i))).append('_');
        }
        return result.toString();
    }

    public static TPreferences userRoot() {
        return USER;
    }

    public static TPreferences systemRoot() {
        return SYSTEM;
    }

    public static TPreferences userNodeForPackage(Class<?> type) {
        return USER.node(packagePath(type));
    }

    public static TPreferences systemNodeForPackage(Class<?> type) {
        return SYSTEM.node(packagePath(type));
    }

    private static String packagePath(Class<?> type) {
        String className = type.getName();
        int end = className.lastIndexOf('.');
        return end < 0 ? "<unnamed>" : className.substring(0, end).replace('.', '/');
    }

    public TPreferences parent() {
        return parent;
    }

    public String name() {
        return name;
    }

    public String absolutePath() {
        if (parent == null) {
            return "/";
        }
        return parent.parent == null ? "/" + name : parent.absolutePath() + "/" + name;
    }

    public TPreferences node(String path) {
        checkActive();
        TPreferences current = this;
        if (path.startsWith("/")) {
            while (current.parent != null) {
                current = current.parent;
            }
            path = path.substring(1);
        }
        if (path.isEmpty()) {
            return current;
        }
        for (String part : path.split("/", -1)) {
            if (part.isEmpty() || part.length() > 80) {
                throw new IllegalArgumentException("Invalid preference node: " + part);
            }
            current = current.child(part);
        }
        return current;
    }

    private synchronized TPreferences child(String part) {
        return children.computeIfAbsent(part, (String key) -> new TPreferences(this, key));
    }

    private void checkActive() {
        if (removed) {
            throw new IllegalStateException("Preference node was removed");
        }
    }

    private void load() throws TBackingStoreException {
        Properties data = new Properties();
        if (file.exists()) {
            try (FileInputStream input = new FileInputStream(file)) {
                data.load(input);
            } catch (IOException | IllegalArgumentException e) {
                throw new TBackingStoreException(e);
            }
        }
        values = data;
    }

    private Properties properties() {
        checkActive();
        if (values == null) {
            try {
                load();
            } catch (TBackingStoreException e) {
                throw new IllegalStateException("Cannot read " + file, e);
            }
        }
        return values;
    }

    public synchronized String[] keys() throws TBackingStoreException {
        checkActive();
        if (values == null) {
            load();
        }
        return values.stringPropertyNames().toArray(new String[0]);
    }

    public synchronized void put(String key, String value) {
        if (key.length() > 80 || value.length() > 8192) {
            throw new IllegalArgumentException("Preference key or value is too long");
        }
        properties().setProperty(key, value);
        dirty = true;
    }

    public synchronized String get(String key, String fallback) {
        return properties().getProperty(Objects.requireNonNull(key), fallback);
    }

    public synchronized void remove(String key) {
        properties().remove(key);
        dirty = true;
    }

    public synchronized void clear() throws TBackingStoreException {
        checkActive();
        values = new Properties();
        dirty = true;
    }

    public synchronized void removeNode() throws TBackingStoreException {
        checkActive();
        if (parent == null) {
            throw new UnsupportedOperationException("Cannot remove the root");
        }
        delete(file.getParentFile());
        markRemoved();
        parent.children.remove(name);
    }

    private void markRemoved() {
        removed = true;
        for (TPreferences child : children.values()) {
            child.markRemoved();
        }
    }

    private static void delete(File entry) throws TBackingStoreException {
        File[] entries = entry.listFiles();
        if (entries != null) {
            for (File child : entries) {
                delete(child);
            }
        }
        if (entry.exists() && !entry.delete()) {
            throw new TBackingStoreException("Cannot delete " + entry);
        }
    }

    public void flush() throws TBackingStoreException {
        save(false);
    }

    public void sync() throws TBackingStoreException {
        save(true);
    }

    private synchronized void save(boolean reload) throws TBackingStoreException {
        checkActive();
        if (dirty) {
            File directory = file.getParentFile();
            if (!directory.isDirectory() && !directory.mkdirs()) {
                throw new TBackingStoreException("Cannot create " + directory);
            }
            try (FileOutputStream output = new FileOutputStream(file)) {
                values.store(output, null);
            } catch (IOException e) {
                throw new TBackingStoreException(e);
            }
            dirty = false;
        } else if (reload) {
            load();
        }
        for (TPreferences child : children.values()) {
            child.save(reload);
        }
    }

    public void putBoolean(String key, boolean value) {
        put(key, Boolean.toString(value));
    }

    public boolean getBoolean(String key, boolean fallback) {
        String value = get(key, "");
        return "true".equalsIgnoreCase(value) || (fallback && !"false".equalsIgnoreCase(value));
    }

    public void putInt(String key, int value) {
        put(key, String.valueOf(value));
    }

    public int getInt(String key, int fallback) {
        String value = get(key, null);
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public void putLong(String key, long value) {
        put(key, String.valueOf(value));
    }

    public long getLong(String key, long fallback) {
        String value = get(key, null);
        try {
            return value == null ? fallback : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public void putFloat(String key, float value) {
        put(key, String.valueOf(value));
    }

    public float getFloat(String key, float fallback) {
        String value = get(key, null);
        try {
            return value == null ? fallback : Float.parseFloat(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public void putDouble(String key, double value) {
        put(key, String.valueOf(value));
    }

    public double getDouble(String key, double fallback) {
        String value = get(key, null);
        try {
            return value == null ? fallback : Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
