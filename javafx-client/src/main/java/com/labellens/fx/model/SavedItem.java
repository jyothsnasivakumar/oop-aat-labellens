package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

/** A history entry or a favourite: a short reference to a product. */
public class SavedItem {

    private final String barcode;
    private final String name;
    private final String brand;
    private final String image;
    private final Double healthScore;
    private final String notes;
    private final String date;

    private SavedItem(String barcode, String name, String brand, String image, Double healthScore, String notes, String date) {
        this.barcode = barcode;
        this.name = name;
        this.brand = brand;
        this.image = image;
        this.healthScore = healthScore;
        this.notes = notes;
        this.date = date;
    }

    public static SavedItem fromJson(JsonObject json) {
        return new SavedItem(
                json.getString("barcode"),
                json.getString("name"),
                json.getString("brand"),
                json.getString("image"),
                json.getNumber("healthScore"),
                json.getString("notes"),
                json.getString("viewedAt", json.getString("savedAt")));
    }

    public String getBarcode() { return barcode; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public String getImage() { return image; }
    public Double getHealthScore() { return healthScore; }
    public String getNotes() { return notes; }
    /** ISO date, trimmed to the day. */
    public String getDay() { return date.length() >= 10 ? date.substring(0, 10) : date; }
}
