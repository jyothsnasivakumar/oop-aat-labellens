package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

import java.util.ArrayList;
import java.util.List;

/** A user's allergies, diets, goals, health conditions and shopping region. */
public class UserProfile {

    private List<String> allergies = new ArrayList<>();
    private List<String> dietaryPreferences = new ArrayList<>();
    private List<String> goals = new ArrayList<>();
    private List<String> healthConditions = new ArrayList<>();
    private String region = "";

    public static UserProfile fromJson(JsonObject json) {
        UserProfile p = new UserProfile();
        p.allergies = json.getStringList("allergies");
        p.dietaryPreferences = json.getStringList("dietaryPreferences");
        p.goals = json.getStringList("goals");
        p.healthConditions = json.getStringList("healthConditions");
        p.region = json.getString("region", "");
        return p;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject()
                .put("allergies", allergies)
                .put("dietaryPreferences", dietaryPreferences)
                .put("goals", goals)
                .put("healthConditions", healthConditions);
        if (region != null && !region.isEmpty()) json.put("region", region);
        return json;
    }

    public List<String> getAllergies() { return allergies; }
    public void setAllergies(List<String> v) { allergies = new ArrayList<>(v); }
    public List<String> getDietaryPreferences() { return dietaryPreferences; }
    public void setDietaryPreferences(List<String> v) { dietaryPreferences = new ArrayList<>(v); }
    public List<String> getGoals() { return goals; }
    public void setGoals(List<String> v) { goals = new ArrayList<>(v); }
    public List<String> getHealthConditions() { return healthConditions; }
    public void setHealthConditions(List<String> v) { healthConditions = new ArrayList<>(v); }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
}
