package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

import java.util.List;

/** One of the three parts of the health score: nutrition, processing or ingredients. */
public record ScorePillar(String key, String label, double weight, double score, double contribution,
                          String summary, List<ScoreDetail> details) {

    public static ScorePillar fromJson(JsonObject j) {
        return new ScorePillar(j.getString("key"), j.getString("label"), j.getDouble("weight", 0),
                j.getDouble("score", 0), j.getDouble("contribution", 0), j.getString("summary"),
                j.getArray("details").mapObjects(ScoreDetail::fromJson));
    }
}
