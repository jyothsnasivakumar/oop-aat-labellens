package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

import java.util.List;

/** A dietitian-style verdict on a product (from AI or from rules). */
public record DietitianOpinion(String verdict, String verdictLabel, String summary, String portionAdvice,
                               List<String> pairingTips, List<String> watchOuts, List<String> goodFor,
                               String source, String disclaimer) {

    public static DietitianOpinion fromJson(JsonObject j) {
        return new DietitianOpinion(j.getString("verdict"), j.getString("verdictLabel"), j.getString("summary"),
                j.getString("portionAdvice"), j.getStringList("pairingTips"), j.getStringList("watchOuts"),
                j.getStringList("goodFor"), j.getString("source"), j.getString("disclaimer"));
    }
}
