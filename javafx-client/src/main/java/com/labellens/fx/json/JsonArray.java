package com.labellens.fx.json;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** A JSON array. */
public class JsonArray {

    private final List<Object> items;

    public JsonArray() {
        this(new ArrayList<>());
    }

    public JsonArray(List<Object> items) {
        this.items = items;
    }

    public int size() {
        return items.size();
    }

    public List<Object> asList() {
        return items;
    }

    /** Converts every object element with the given factory (e.g. Product::fromJson). */
    public <T> List<T> mapObjects(Function<JsonObject, T> factory) {
        List<T> out = new ArrayList<>();
        for (Object o : items) {
            if (o instanceof JsonObject obj) out.add(factory.apply(obj));
        }
        return out;
    }
}
