package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

/** One line of a score pillar, e.g. "Sugars 12 g → -3 points". */
public record ScoreDetail(String label, String value, double points, String kind, String note) {

    public static ScoreDetail fromJson(JsonObject j) {
        return new ScoreDetail(j.getString("label"), j.getString("value"), j.getDouble("points", 0),
                j.getString("kind", "info"), j.getString("note"));
    }
}
