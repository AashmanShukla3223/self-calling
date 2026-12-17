package com.parallax.selfcalling.testutil;

import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * In-memory SharedPreferences for JVM unit tests: no Android runtime, no files,
 * no async surprises (apply() is synchronous here).
 */
public class FakeSharedPreferences implements SharedPreferences {

    private final Map<String, Object> values = new HashMap<>();

    @Override
    public Map<String, ?> getAll() {
        synchronized (values) {
            return Collections.unmodifiableMap(new HashMap<>(values));
        }
    }

    @Override
    public String getString(String key, String defValue) {
        synchronized (values) {
            Object v = values.get(key);
            return v instanceof String ? (String) v : defValue;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<String> getStringSet(String key, Set<String> defValues) {
        synchronized (values) {
            Object v = values.get(key);
            return v instanceof Set ? new HashSet<>((Set<String>) v) : defValues;
        }
    }

    @Override
    public int getInt(String key, int defValue) {
        synchronized (values) {
            Object v = values.get(key);
            return v instanceof Integer ? (Integer) v : defValue;
        }
    }

    @Override
    public long getLong(String key, long defValue) {
        synchronized (values) {
            Object v = values.get(key);
            return v instanceof Long ? (Long) v : defValue;
        }
    }

    @Override
    public float getFloat(String key, float defValue) {
        synchronized (values) {
            Object v = values.get(key);
            return v instanceof Float ? (Float) v : defValue;
        }
    }

    @Override
    public boolean getBoolean(String key, boolean defValue) {
        synchronized (values) {
            Object v = values.get(key);
            return v instanceof Boolean ? (Boolean) v : defValue;
        }
    }

    @Override
    public boolean contains(String key) {
        synchronized (values) {
            return values.containsKey(key);
        }
    }

    @Override
    public SharedPreferences.Editor edit() {
        // Return the interface type: the concrete Editor is private, and Java
        // cannot chain calls on a value whose static type is inaccessible.
        return new Editor();
    }

    @Override
    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
    }

    private final class Editor implements SharedPreferences.Editor {

        private final Map<String, Object> pending = new HashMap<>();
        private final Set<String> removals = new HashSet<>();
        private boolean clear;

        @Override
        public Editor putString(String key, String value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public Editor putStringSet(String key, Set<String> value) {
            pending.put(key, value == null ? null : new HashSet<>(value));
            return this;
        }

        @Override
        public Editor putInt(String key, int value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public Editor putLong(String key, long value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public Editor putFloat(String key, float value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public Editor putBoolean(String key, boolean value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public Editor remove(String key) {
            removals.add(key);
            return this;
        }

        @Override
        public Editor clear() {
            clear = true;
            return this;
        }

        @Override
        public boolean commit() {
            synchronized (values) {
                if (clear) values.clear();
                for (String key : removals) values.remove(key);
                for (Map.Entry<String, Object> e : pending.entrySet()) {
                    if (e.getValue() == null) {
                        values.remove(e.getKey());
                    } else {
                        values.put(e.getKey(), e.getValue());
                    }
                }
            }
            return true;
        }

        @Override
        public void apply() {
            commit();
        }
    }
}
