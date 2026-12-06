package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

/** An additive or ingredient of concern found in the label, with its risk level and source. */
public record IngredientFinding(String kind, String code, String name, String function,
                                String risk, String summary, String source) {

    public static IngredientFinding fromJson(JsonObject j) {
        return new IngredientFinding(j.getString("kind"), j.getString("code"), j.getString("name"),
                j.getString("function"), j.getString("risk", "none"), j.getString("summary"), j.getString("source"));
    }

    public String displayName() {
        return code.isEmpty() ? name : code + " · " + name;
    }
}
