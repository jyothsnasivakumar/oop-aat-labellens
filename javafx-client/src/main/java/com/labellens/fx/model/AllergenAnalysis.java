package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

import java.util.ArrayList;
import java.util.List;

/** The allergy check for the signed-in user: RED, AMBER or GREEN. */
public record AllergenAnalysis(String status, String title, List<String> matches, List<String> warnings, String disclaimer) {

    public static AllergenAnalysis fromJson(JsonObject j) {
        List<String> matches = new ArrayList<>();
        for (JsonObject m : j.getArray("matches").mapObjects(o -> o)) {
            matches.add(m.getString("allergen") + ": " + m.getString("explanation"));
        }
        return new AllergenAnalysis(j.getString("status", "GREEN"), j.getString("title"), matches,
                j.getStringList("warnings"), j.getString("disclaimer"));
    }
}
