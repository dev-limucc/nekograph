package org.nekograph.core;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.tgnet.TLObject;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

/** An object of Telegram as text that people can read. */
public final class Json {

    private static final int DEPTH = 16;

    private Json() {
    }

    public static String of(TLObject object) {
        try {
            return ((JSONObject) value(object, 0)).toString(2).replace("\\/", "/");
        } catch (JSONException | IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object value(Object object, int depth) throws JSONException, IllegalAccessException {
        if (object instanceof Number || object instanceof Boolean || object instanceof String) return object;
        if (object instanceof byte[]) return Base64.encodeToString((byte[]) object, Base64.NO_WRAP);
        if (depth > DEPTH) return "…";
        if (object instanceof List) {
            final JSONArray list = new JSONArray();
            for (Object one : (List<?>) object) {
                final Object value = value(one, depth + 1);
                if (value != null) list.put(value);
            }
            return list;
        }
        if (!(object instanceof TLObject)) return null;
        final JSONObject all = new JSONObject().put("_", object.getClass().getSimpleName());
        for (Field field : object.getClass().getFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.getDeclaringClass() == TLObject.class) continue;
            field.setAccessible(true);
            // nothing is written for null, and JSON has no word for an endless number
            final Object value = value(field.get(object), depth + 1);
            if (value instanceof Double && !Double.isFinite((Double) value) || value instanceof Float && !Float.isFinite((Float) value)) continue;
            all.put(field.getName(), value);
        }
        return all;
    }
}
