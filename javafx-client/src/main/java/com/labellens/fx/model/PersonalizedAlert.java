package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

/** A warning or tip for the user's diet, goals or health conditions. */
public record PersonalizedAlert(String type, String title, String description, String guideline) {

    public static PersonalizedAlert fromJson(JsonObject j) {
        return new PersonalizedAlert(j.getString("type", "info"), j.getString("title"),
                j.getString("description"), j.getString("guidelineStandard"));
    }
}
