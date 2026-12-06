package com.labellens.fx.model;

import java.util.List;

/** A selectable value with an id the API understands and a label people read. */
public record Option(String id, String label) {

    public static final List<Option> ALLERGIES = List.of(
            new Option("peanuts", "Peanuts"), new Option("tree nuts", "Tree nuts"), new Option("milk", "Milk"),
            new Option("eggs", "Eggs"), new Option("soy", "Soy"), new Option("wheat", "Wheat"),
            new Option("gluten", "Gluten"), new Option("sesame", "Sesame"), new Option("fish", "Fish"),
            new Option("shellfish", "Shellfish"), new Option("mustard", "Mustard"), new Option("celery", "Celery"));

    public static final List<Option> DIETS = List.of(
            new Option("vegetarian", "Vegetarian (no meat/fish)"),
            new Option("eggetarian", "Eggetarian (vegetarian + eggs)"),
            new Option("vegan", "Vegan (strict plant-based)"),
            new Option("pescatarian", "Pescatarian (fish, no meat)"),
            new Option("jain", "Jain (no root vegetables/onion/garlic)"),
            new Option("no_onion_garlic", "Satvik (no onion & garlic)"),
            new Option("halal", "Halal (no pork/alcohol/gelatin)"),
            new Option("kosher", "Kosher (no pork/shellfish)"));

    public static final List<Option> GOALS = List.of(
            new Option("reduce_sugar", "Reduce added sugar"),
            new Option("reduce_sodium", "Lower sodium / salt"),
            new Option("increase_protein", "Increase protein intake"),
            new Option("increase_fibre", "Boost dietary fibre"),
            new Option("less_processed", "Avoid ultra-processed (NOVA 4)"));

    public static final List<Option> CONDITIONS = List.of(
            new Option("diabetes", "Diabetes / blood sugar management"),
            new Option("high_blood_pressure", "High blood pressure"),
            new Option("high_cholesterol", "High cholesterol / heart health"));

    public static final List<Option> SEARCH_FILTERS = List.of(
            new Option("all", "All"), new Option("lower_sugar", "Lower sugar"),
            new Option("lower_sodium", "Lower sodium"), new Option("higher_protein", "Higher protein"),
            new Option("higher_fibre", "Higher fibre"), new Option("less_processed", "Less processed"));

    @Override
    public String toString() {
        return label;
    }
}
