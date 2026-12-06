package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

import java.util.List;

/** The health score and everything that explains it. */
public class NutritionAnalysis {

    private int healthScore;
    private String grade;
    private String formula;
    private String dataCompleteness;
    private List<String> missingDataNotes;
    private Integer novaGroup;
    private String novaDescription;
    private List<String> positives;
    private List<String> concerns;
    private String nutriScoreGrade;
    private List<ScorePillar> pillars;
    private List<IngredientFinding> findings;

    public static NutritionAnalysis fromJson(JsonObject j) {
        NutritionAnalysis n = new NutritionAnalysis();
        n.healthScore = j.getInt("healthScore", 0);
        n.grade = j.getString("healthScoreGrade", "?");
        n.formula = j.getString("calculationFormula");
        n.dataCompleteness = j.getString("dataCompleteness", "low");
        n.missingDataNotes = j.getStringList("missingDataNotes");
        Double nova = j.getNumber("novaGroup");
        n.novaGroup = nova == null ? null : nova.intValue();
        n.novaDescription = j.getString("novaDescription");
        n.positives = j.getStringList("positiveAttributes");
        n.concerns = j.getStringList("potentialConcerns");
        n.nutriScoreGrade = j.getObject("nutriScore").getString("grade", "");
        n.pillars = j.getArray("pillars").mapObjects(ScorePillar::fromJson);
        n.findings = j.getArray("ingredientFindings").mapObjects(IngredientFinding::fromJson);
        return n;
    }

    public int getHealthScore() { return healthScore; }
    public String getGrade() { return grade; }
    public String getFormula() { return formula; }
    public String getDataCompleteness() { return dataCompleteness; }
    public List<String> getMissingDataNotes() { return missingDataNotes; }
    public Integer getNovaGroup() { return novaGroup; }
    public String getNovaDescription() { return novaDescription; }
    public List<String> getPositives() { return positives; }
    public List<String> getConcerns() { return concerns; }
    public String getNutriScoreGrade() { return nutriScoreGrade; }
    public List<ScorePillar> getPillars() { return pillars; }
    public List<IngredientFinding> getFindings() { return findings; }
}
