package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

import java.util.List;

/** A review written by a registered dietitian. */
public record DietitianReview(String barcode, String productName, String brand, String dietitianName,
                              String credentials, String verdict, int rating, String comment,
                              List<String> suitableFor, String updatedAt) {

    public static final List<String> VERDICTS = List.of("everyday", "occasional", "rarely", "avoid");

    public static DietitianReview fromJson(JsonObject j) {
        return new DietitianReview(j.getString("barcode"), j.getString("productName"), j.getString("brand"),
                j.getString("dietitianName"), j.getString("credentials"), j.getString("verdict"),
                j.getInt("rating", 0), j.getString("comment"), j.getStringList("suitableFor"),
                j.getString("updatedAt"));
    }

    public String stars() {
        return "★".repeat(Math.max(0, rating)) + "☆".repeat(Math.max(0, 5 - rating));
    }
}
