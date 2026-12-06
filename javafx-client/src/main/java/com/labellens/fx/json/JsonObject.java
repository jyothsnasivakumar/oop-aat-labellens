package com.labellens.fx.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A JSON object with typed getters that return a default instead of throwing when a key is missing. */
public class JsonObject {

    private final Map<String, Object> values;

    public JsonObject() {
        this(new LinkedHashMap<>());
    }

    public JsonObject(Map<String, Object> values) {
        this.values = values;
    }

    public boolean has(String key) {
        return values.containsKey(key) && values.get(key) != null;
    }

    public Object get(String key) {
        return values.get(key);
    }

    public String getString(String key) {
        return getString(key, "");
    }

    public String getString(String key, String fallback) {
        Object v = values.get(key);
        if (v == null) return fallback;
        if (v instanceof Double d && d == Math.rint(d)) return String.valueOf(d.longValue());
        return v.toString();
    }

    public double getDouble(String key, double fallback) {
        Object v = values.get(key);
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof String s) {
            try { return Double.parseDouble(s); } catch (NumberFormatException ignored) { }
        }
        return fallback;
    }

    /** Returns the number, or null when the key is missing or not numeric. */
    public Double getNumber(String key) {
        Object v = values.get(key);
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof String s) {
            try { return Double.parseDouble(s); } catch (NumberFormatException ignored) { }
        }
        return null;
    }

    public int getInt(String key, int fallback) {
        return (int) Math.round(getDouble(key, fallback));
    }

    public boolean getBoolean(String key, boolean fallback) {
        Object v = values.get(key);
        return v instanceof Boolean b ? b : fallback;
    }

    public JsonObject getObject(String key) {
        Object v = values.get(key);
        return v instanceof JsonObject obj ? obj : new JsonObject();
    }

    public JsonArray getArray(String key) {
        Object v = values.get(key);
        return v instanceof JsonArray arr ? arr : new JsonArray();
    }

    public List<String> getStringList(String key) {
        List<String> out = new ArrayList<>();
        for (Object o : getArray(key).asList()) {
            if (o != null) out.add(o.toString());
        }
        return out;
    }

    public JsonObject put(String key, Object value) {
        values.put(key, value);
        return this;
    }

    public Map<String, Object> asMap() {
        return values;
    }

    @Override
    public String toString() {
        return Json.stringify(this);
    }
}
