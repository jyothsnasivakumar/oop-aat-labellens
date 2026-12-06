package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

import java.util.List;

/** A healthier product in the same category, with why it is better. */
public record Alternative(Product product, int rank, String whyBetter, List<String> tradeOffs, double scoreDifference) {

    public static Alternative fromJson(JsonObject j) {
        return new Alternative(Product.fromJson(j.getObject("product")), j.getInt("rank", 0),
                j.getString("whyBetter"), j.getStringList("tradeOffs"), j.getDouble("scoreDifference", 0));
    }
}
