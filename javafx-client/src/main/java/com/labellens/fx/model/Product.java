package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

import java.util.List;

/** A product as the API returns it, already scored and checked for the user. */
public class Product {

    private String barcode;
    private String name;
    private String brand;
    private String image;
    private String category;
    private String servingSize;
    private String ingredientsText;
    private List<String> allergensTags;
    private List<String> tracesTags;
    private JsonObject nutrients;
    private NutritionAnalysis analysis;
    private AllergenAnalysis allergenAnalysis;
    private List<PersonalizedAlert> alerts;
    private String regionName;
    private boolean availableInRegion;
    private String dataSource;

    public static Product fromJson(JsonObject j) {
        Product p = new Product();
        p.barcode = j.getString("barcode");
        p.name = j.getString("name", "Unknown product");
        p.brand = j.getString("brand", "Unknown brand");
        p.image = j.getString("image");
        p.category = j.getString("category");
        p.servingSize = j.getString("servingSize");
        p.ingredientsText = j.getString("ingredientsText");
        p.allergensTags = j.getStringList("allergensTags");
        p.tracesTags = j.getStringList("tracesTags");
        p.nutrients = j.getObject("nutrients");
        p.analysis = NutritionAnalysis.fromJson(j.getObject("nutritionAnalysis"));
        p.allergenAnalysis = j.has("allergenAnalysis") ? AllergenAnalysis.fromJson(j.getObject("allergenAnalysis")) : null;
        p.alerts = j.getObject("personalizedWarnings").getArray("alerts").mapObjects(PersonalizedAlert::fromJson);
        p.regionName = j.getString("regionName");
        p.availableInRegion = j.getBoolean("availableInRegion", true);
        p.dataSource = j.getString("dataSource");
        return p;
    }

    /** A nutrient per 100 g, looked up as "sugars" or "sugars_100g"; null if the label doesn't say. */
    public Double nutrient(String key) {
        Double v = nutrients.getNumber(key);
        return v != null ? v : nutrients.getNumber(key + "_100g");
    }

    public String dataSourceLabel() {
        return switch (dataSource) {
            case "openfoodfacts_live" -> "Open Food Facts";
            case "verified_catalog" -> "Built-in catalog";
            case "user_submitted" -> "Added by a user";
            default -> dataSource;
        };
    }

    public String getBarcode() { return barcode; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public String getImage() { return image; }
    public String getCategory() { return category; }
    public String getServingSize() { return servingSize; }
    public String getIngredientsText() { return ingredientsText; }
    public List<String> getAllergensTags() { return allergensTags; }
    public List<String> getTracesTags() { return tracesTags; }
    public NutritionAnalysis getAnalysis() { return analysis; }
    public AllergenAnalysis getAllergenAnalysis() { return allergenAnalysis; }
    public List<PersonalizedAlert> getAlerts() { return alerts; }
    public String getRegionName() { return regionName; }
    public boolean isAvailableInRegion() { return availableInRegion; }
}
