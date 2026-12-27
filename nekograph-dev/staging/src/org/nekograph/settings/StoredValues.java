package org.nekograph.settings;

import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.core.BackupPart;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

/** Values that are no settings of ours, in the backup. Each one with its type: Telegram would not start with another one in its file. */
final class StoredValues implements BackupPart.Own {

    private static final class Type {
        final Class<?> kind;
        final int min, max;

        Type(Class<?> kind, int min, int max) {
            this.kind = kind;
            this.min = min;
            this.max = max;
        }
    }

    private final IntFunction<SharedPreferences> file;
    private final Map<String, Type> types = new HashMap<>();

    /** file: where they are for an account */
    StoredValues(IntFunction<SharedPreferences> file) {
        this.file = file;
    }

    private StoredValues add(Type type, String... keys) {
        for (String key : keys) types.put(key, type);
        return this;
    }

    StoredValues flags(String... keys) {
        return add(new Type(Boolean.class, 0, 1), keys);
    }

    /** Within these limits; both belong to them. */
    StoredValues numbers(int min, int max, String... keys) {
        return add(new Type(Integer.class, min, max), keys);
    }

    StoredValues longs(String... keys) {
        return add(new Type(Long.class, 0, Integer.MAX_VALUE), keys);
    }

    StoredValues texts(String... keys) {
        return add(new Type(String.class, 0, 0), keys);
    }

    @Override
    public JSONObject save(int account) throws JSONException {
        final Map<String, ?> all = file.apply(account).getAll();
        final JSONObject saved = new JSONObject();
        for (Map.Entry<String, Type> one : types.entrySet()) {
            final Object value = all.get(one.getKey());
            if (one.getValue().kind.isInstance(value)) saved.put(one.getKey(), value);
        }
        return saved.length() == 0 ? null : saved;
    }

    /** What the file does not have, or has with another type, gets its default back. */
    @Override
    public void load(int account, JSONObject saved) {
        final SharedPreferences.Editor edit = file.apply(account).edit();
        for (Map.Entry<String, Type> one : types.entrySet()) {
            final String key = one.getKey();
            final Type type = one.getValue();
            final Object value = saved.opt(key);
            if (type.kind == Boolean.class && value instanceof Boolean) edit.putBoolean(key, (Boolean) value);
            else if (type.kind == String.class && value instanceof String) edit.putString(key, (String) value);
            else if (type.kind == Integer.class && value instanceof Number) edit.putInt(key, Math.max(type.min, Math.min(type.max, ((Number) value).intValue())));
            else if (type.kind == Long.class && value instanceof Number) edit.putLong(key, Math.max(type.min, ((Number) value).longValue()));
            else edit.remove(key);
        }
        edit.commit();
    }
}
