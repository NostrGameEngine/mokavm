/*
 *  Copyright 2014 Alexey Andreev.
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

import java.util.function.Supplier;
import org.teavm.classlib.PlatformDetector;
import org.teavm.classlib.java.lang.TObject;
import org.teavm.classlib.java.lang.TThrowable;
import org.teavm.classlib.java.util.THashMap;
import org.teavm.classlib.java.util.TMap;
import org.teavm.jso.impl.JS;

public class TLogger {
    public static final String GLOBAL_LOGGER_NAME = "global";
    private static final TMap<String, TLogger> loggerCache = new THashMap<>();
    private final String name;
    private volatile TLogger parent;
    private volatile TLevel level;

    TLogger(String name) {
        this.name = name;
        if ("".equals(name)) {
            level = TLevel.INFO;
        }
    }

    public static TLogger getGlobal() {
        return getLogger(GLOBAL_LOGGER_NAME);
    }

    public static synchronized TLogger getLogger(String name) {
        TLogger logger = loggerCache.get(name);
        if (logger == null) {
            logger = new TLogger(name);
            int dotIndex = name.lastIndexOf('.');
            if (dotIndex >= 0) {
                String parentName = name.substring(0, dotIndex);
                logger.parent = getLogger(parentName);
            } else if (!name.isEmpty()) {
                logger.parent = getLogger("");
            }
            loggerCache.put(name, logger);
        }
        return logger;
    }

    public static TLogger getAnonymousLogger() {
        var logger = new TLogger(null);
        logger.parent = getLogger("");
        return logger;
    }

    public void log(TLogRecord record) {
        if (!isLoggable(record.getLevel())) {
            return;
        }
        String message = format(record.getMessage(), record.getParameters());
        if (PlatformDetector.isLowLevel()) {
            System.out.println("[" + record.getLevel().getName() + "] " + message);
            if (record.getThrown() != null) {
                record.getThrown().printStackTrace(System.out);
            }
        } else {
            if (record.getLevel().intValue() >= TLevel.SEVERE.intValue()) {
                JS.invoke(JS.global("console"), JS.wrap("error"), JS.wrap(message));
            } else if (record.getLevel().intValue() >= TLevel.WARNING.intValue()) {
                JS.invoke(JS.global("console"), JS.wrap("warn"), JS.wrap(message));
            } else {
                JS.invoke(JS.global("console"), JS.wrap("info"), JS.wrap(message));
            }
        }
    }

    static String format(String message, Object[] params) {
        if (message == null || params == null || params.length == 0) {
            return message;
        }
        StringBuilder sb = new StringBuilder();
        int literalStart = 0;
        for (int open = message.indexOf('{'); open >= 0; open = message.indexOf('{', open + 1)) {
            int cursor = open + 1;
            int param = 0;
            while (cursor < message.length()) {
                int digit = message.charAt(cursor) - '0';
                if (digit < 0 || digit > 9) {
                    break;
                }
                param = param >= 0 && param <= (Integer.MAX_VALUE - digit) / 10 ? param * 10 + digit : -1;
                ++cursor;
            }
            if (cursor > open + 1 && cursor < message.length() && message.charAt(cursor) == '}'
                    && param >= 0 && param < params.length) {
                sb.append(message, literalStart, open).append(params[param]);
                literalStart = cursor + 1;
            }
        }
        return literalStart == 0 ? message : sb.append(message, literalStart, message.length()).toString();
    }

    public void log(TLevel level, String msg, Object[] params) {
        if (!isLoggable(level)) {
            return;
        }
        TLogRecord record = new TLogRecord(level, msg);
        record.setParameters(params);
        log(record);
    }

    public void log(TLevel level, String msg) {
        if (isLoggable(level)) {
            log(new TLogRecord(level, msg));
        }
    }

    public void log(TLevel level, String msg, TObject param1) {
        if (!isLoggable(level)) {
            return;
        }
        TLogRecord record = new TLogRecord(level, msg);
        record.setParameters(new Object[] { param1 });
        log(record);
    }

    public void log(TLevel level, String msg, TThrowable thrown) {
        if (!isLoggable(level)) {
            return;
        }
        TLogRecord record = new TLogRecord(level, msg);
        record.setThrown(thrown);
        log(record);
    }

    public void log(TLevel level, Supplier<String> msgSupplier) {
        if (isLoggable(level)) {
            log(new TLogRecord(level, msgSupplier.get()));
        }
    }

    public void log(TLevel level, TThrowable thrown, Supplier<String> msgSupplier) {
        if (!isLoggable(level)) {
            return;
        }
        var record = new TLogRecord(level, msgSupplier.get());
        record.setThrown(thrown);
        log(record);
    }

    public void logp(TLevel level, String sourceClass, String sourceMethod, String msg) {
        if (!isLoggable(level)) {
            return;
        }
        var record = new TLogRecord(level, msg);
        record.setSourceClassName(sourceClass);
        record.setSourceMethodName(sourceMethod);
        log(record);
    }

    public void logp(TLevel level, String sourceClass, String sourceMethod, String msg, Object[] params) {
        if (!isLoggable(level)) {
            return;
        }
        var record = new TLogRecord(level, msg);
        record.setSourceClassName(sourceClass);
        record.setSourceMethodName(sourceMethod);
        record.setParameters(params);
        log(record);
    }

    public void logp(TLevel level, String sourceClass, String sourceMethod, Supplier<String> msgSupplier) {
        if (!isLoggable(level)) {
            return;
        }
        var record = new TLogRecord(level, msgSupplier.get());
        record.setSourceClassName(sourceClass);
        record.setSourceMethodName(sourceMethod);
        log(record);
    }

    public void logp(TLevel level, String sourceClass, String sourceMethod, String msg, Object param1) {
        if (!isLoggable(level)) {
            return;
        }
        var record = new TLogRecord(level, msg);
        record.setSourceClassName(sourceClass);
        record.setSourceMethodName(sourceMethod);
        record.setParameters(new Object[] { param1 });
        log(record);
    }

    public void logp(TLevel level, String sourceClass, String sourceMethod, String msg, TThrowable thrown) {
        if (!isLoggable(level)) {
            return;
        }
        var record = new TLogRecord(level, msg);
        record.setSourceClassName(sourceClass);
        record.setSourceMethodName(sourceMethod);
        record.setThrown(thrown);
        log(record);
    }

    public void logp(TLevel level, String sourceClass, String sourceMethod, TThrowable thrown,
            Supplier<String> msgSupplier) {
        if (!isLoggable(level)) {
            return;
        }
        var record = new TLogRecord(level, msgSupplier.get());
        record.setSourceClassName(sourceClass);
        record.setSourceMethodName(sourceMethod);
        record.setThrown(thrown);
        log(record);
    }

    public void severe(String msg) {
        log(TLevel.SEVERE, msg);
    }

    public void severe(Supplier<String> msgSupplier) {
        log(TLevel.SEVERE, msgSupplier);
    }

    public void warning(String msg) {
        log(TLevel.WARNING, msg);
    }

    public void warning(Supplier<String> msgSupplier) {
        log(TLevel.WARNING, msgSupplier);
    }

    public void info(String msg) {
        log(TLevel.INFO, msg);
    }

    public void info(Supplier<String> msgSupplier) {
        log(TLevel.INFO, msgSupplier);
    }

    public void config(String msg) {
        log(TLevel.CONFIG, msg);
    }

    public void config(Supplier<String> msgSupplier) {
        log(TLevel.CONFIG, msgSupplier);
    }

    public void fine(String msg) {
        log(TLevel.FINE, msg);
    }

    public void fine(Supplier<String> msgSupplier) {
        log(TLevel.FINE, msgSupplier);
    }

    public void finer(String msg) {
        log(TLevel.FINER, msg);
    }

    public void finer(Supplier<String> msgSupplier) {
        log(TLevel.FINER, msgSupplier);
    }

    public void finest(String msg) {
        log(TLevel.FINEST, msg);
    }

    public void finest(Supplier<String> msgSupplier) {
        log(TLevel.FINEST, msgSupplier);
    }

    public void throwing(String sourceClass, String sourceMethod, TThrowable thrown) {
        if (!isLoggable(TLevel.FINEST)) {
            return;
        }
        var record = new TLogRecord(TLevel.FINEST, "THROW");
        record.setThrown(thrown);
        record.setSourceClassName(sourceClass);
        record.setSourceMethodName(sourceMethod);
        log(record);
    }

    public boolean isLoggable(TLevel level) {
        int value = level.intValue();
        for (TLogger logger = this; logger != null; logger = logger.parent) {
            TLevel threshold = logger.level;
            if (threshold != null) {
                return threshold != TLevel.OFF && value >= threshold.intValue();
            }
        }
        return value >= TLevel.INFO.intValue();
    }

    public TLevel getLevel() {
        return level;
    }

    public void setLevel(TLevel level) {
        this.level = level;
    }

    public String getName() {
        return name;
    }

    public TLogger getParent() {
        return parent;
    }

    public void setParent(TLogger parent) {
        this.parent = parent;
    }

}
