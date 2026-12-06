package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.json.JsonArray;
import com.labellens.fx.json.JsonObject;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Add a product that isn't in any database, in two steps:
 * 1. look it up (label photos read by AI, name match on Open Food Facts, or AI web search);
 * 2. check and correct the details, then save.
 */
public class AddProductView extends View {

    private static final String[][] NUTRIENT_FIELDS = {
            {"energy-kcal", "Energy (kcal)"}, {"carbohydrates", "Carbohydrates (g)"}, {"sugars", "Sugars (g)"},
            {"proteins", "Protein (g)"}, {"fat", "Total fat (g)"}, {"saturated-fat", "Saturated fat (g)"},
            {"fiber", "Fibre (g)"}, {"salt", "Salt (g)"}};
    private static final long MAX_PHOTO_BYTES = 2_900_000; // the server accepts up to 4 MB of base64 per photo
    private static final int MAX_THUMBNAIL_CHARS = 200_000;

    private final VBox page = new VBox(16);
    private final ScrollPane scroll = new ScrollPane(page);

    // step 1
    private final TextField barcode = new TextField();
    private final TextField name = new TextField();
    private final TextField brand = new TextField();
    private final List<String> photos = new ArrayList<>();
    private final Label photoLabel = new Label("No photos chosen");
    private final Label step1Status = new Label();
    private final ProgressIndicator spinner = new ProgressIndicator();

    // step 2
    private final VBox step2 = new VBox(12);
    private final TextField category = new TextField();
    private final TextField servingSize = new TextField();
    private final TextArea ingredients = new TextArea();
    private final Map<String, TextField> nutrientFields = new LinkedHashMap<>();
    private final Label step2Status = new Label();
    private JsonObject lookup;

    public AddProductView(MainWindow app) {
        super(app);
        page.setPadding(new Insets(20));
        scroll.setFitToWidth(true);
        barcode.setTextFormatter(new javafx.scene.control.TextFormatter<String>(c ->
                c.getControlNewText().matches("\\d{0,14}") ? c : null));
        spinner.setMaxSize(24, 24);
        spinner.setVisible(false);
        ingredients.setWrapText(true);
        ingredients.setPrefRowCount(4);

        Button choosePhotos = new Button("Choose label photos…");
        choosePhotos.setOnAction(e -> choosePhotos());
        Button clearPhotos = new Button("Clear");
        clearPhotos.setOnAction(e -> { photos.clear(); photoLabel.setText("No photos chosen"); });
        Button find = new Button("Find product details");
        find.getStyleClass().add("primary-button");
        find.setOnAction(e -> runLookup(find));

        GridPane form = grid();
        form.addRow(0, new Label("Barcode"), barcode);
        form.addRow(1, new Label("Product name"), name);
        form.addRow(2, new Label("Brand"), brand);
        form.addRow(3, new Label("Label photos"), new HBox(8, choosePhotos, clearPhotos, photoLabel));
        HBox actions = new HBox(10, find, spinner, step1Status);
        actions.setAlignment(Pos.CENTER_LEFT);
        step1Status.setWrapText(true);

        page.getChildren().addAll(
                Ui.card(Ui.heading("1. Tell us about the product"),
                        Ui.muted("Optional: up to 3 photos (front, ingredients, nutrition table; JPEG, PNG or WebP under 2.9 MB). "
                                + "With a Gemini key on the server they are read automatically."),
                        form, actions),
                step2);
    }

    @Override
    public Parent getRoot() {
        return scroll;
    }

    @Override
    public String getTitle() {
        return "Add a product";
    }

    /** Starts a new submission for this barcode (from a failed barcode lookup). */
    public void prefill(String code) {
        reset();
        barcode.setText(code);
    }

    private void reset() {
        lookup = null;
        photos.clear();
        photoLabel.setText("No photos chosen");
        name.clear();
        brand.clear();
        step1Status.setText("");
        step2.getChildren().clear();
    }

    private void choosePhotos() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose label photos");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png", "*.webp"));
        List<File> files = chooser.showOpenMultipleDialog(app.getStage());
        if (files == null) return;
        for (File f : files) {
            if (photos.size() >= 3) break;
            if (f.length() > MAX_PHOTO_BYTES) {
                Ui.showError(f.getName() + " is too large (max 2.9 MB). Resize it and try again.");
                continue;
            }
            try {
                photos.add(dataUrl(f));
            } catch (IOException ex) {
                Ui.showError("Couldn't read " + f.getName() + ": " + ex.getMessage());
            }
        }
        photoLabel.setText(photos.size() + " photo(s) chosen");
    }

    private static String dataUrl(File f) throws IOException {
        String n = f.getName().toLowerCase(Locale.ROOT);
        String mime = n.endsWith(".png") ? "image/png" : n.endsWith(".webp") ? "image/webp" : "image/jpeg";
        return "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(f.toPath()));
    }

    // -------------------------------------------------------------- step 1

    private void runLookup(Button find) {
        if (!barcode.getText().matches("\\d{6,14}")) { step1Status.setText("Enter a valid barcode (6–14 digits)."); return; }
        if (name.getText().isBlank()) { step1Status.setText("Product name is required."); return; }
        find.setDisable(true);
        spinner.setVisible(true);
        step1Status.setText("Looking for ingredients and nutrition… this can take up to a minute.");
        Ui.runAsync(() -> ApiClient.get().lookupNewProduct(barcode.getText(), name.getText().trim(), brand.getText().trim(), photos),
                res -> {
                    find.setDisable(false);
                    spinner.setVisible(false);
                    step1Status.setText("");
                    lookup = res;
                    showStep2(res);
                }, err -> {
                    find.setDisable(false);
                    spinner.setVisible(false);
                    step1Status.setText(Ui.message(err));
                });
    }

    // -------------------------------------------------------------- step 2

    private void showStep2(JsonObject res) {
        JsonObject draft = res.getObject("draft");
        JsonObject provenance = res.getObject("provenance");

        String method = provenance.getString("method", "manual");
        String methodText = switch (method) {
            case "label_photo" -> "Read from your label photos";
            case "off_name_match" -> "Matched on Open Food Facts";
            case "ai_web_lookup" -> "Found by AI web search — please check against the pack";
            default -> "Nothing found automatically — enter the details from the pack";
        };
        VBox steps = new VBox(2);
        for (JsonObject s : res.getArray("steps").mapObjects(o -> o)) {
            steps.getChildren().add(Ui.label("•  " + s.getString("step") + ": " + s.getString("status").replace('_', ' ')
                    + (s.getString("detail").isEmpty() ? "" : " — " + s.getString("detail")), "small"));
        }

        if (!draft.getString("name").isEmpty()) name.setText(draft.getString("name"));
        if (!draft.getString("brand").isEmpty()) brand.setText(draft.getString("brand"));
        category.setText(draft.getString("category"));
        servingSize.setText(draft.getString("servingSize"));
        ingredients.setText(draft.getString("ingredientsText"));

        GridPane details = grid();
        details.addRow(0, new Label("Category"), category);
        details.addRow(1, new Label("Serving size"), servingSize);
        details.addRow(2, new Label("Ingredients"), ingredients);

        GridPane nutrition = grid();
        nutrientFields.clear();
        JsonObject nutrients = draft.getObject("nutrients");
        for (int i = 0; i < NUTRIENT_FIELDS.length; i++) {
            TextField tf = new TextField(nutrients.has(NUTRIENT_FIELDS[i][0]) ? Ui.num(nutrients.getNumber(NUTRIENT_FIELDS[i][0])) : "");
            tf.setPrefColumnCount(6);
            nutrientFields.put(NUTRIENT_FIELDS[i][0], tf);
            nutrition.add(new Label(NUTRIENT_FIELDS[i][1]), (i % 2) * 2, i / 2);
            nutrition.add(tf, (i % 2) * 2 + 1, i / 2);
        }

        JsonObject preview = res.getObject("preview").getObject("nutritionAnalysis");
        HBox previewRow = new HBox(12, Ui.scoreBadge(preview.getNumber("healthScore"), 56),
                Ui.label("Estimated health score with the details found so far. It updates when you save.", "muted"));
        previewRow.setAlignment(Pos.CENTER_LEFT);

        Button save = new Button("Save product");
        save.getStyleClass().add("primary-button");
        save.setOnAction(e -> save(save, draft, provenance));
        HBox actions = new HBox(10, save, step2Status);
        actions.setAlignment(Pos.CENTER_LEFT);
        step2Status.setText("");

        step2.getChildren().setAll(Ui.card(
                Ui.heading("2. Check the details"),
                Ui.chip(methodText, method.equals("ai_web_lookup") || method.equals("manual") ? "amber" : "green"),
                steps, previewRow, details,
                Ui.label("Nutrition per 100 g / 100 ml", "subheading"), nutrition,
                Ui.muted("Add the ingredients list or at least 3 nutrition values so the product can be scored."),
                actions));
        HBox.setHgrow(ingredients, Priority.ALWAYS);
    }

    private void save(Button save, JsonObject draft, JsonObject provenance) {
        JsonObject numeric = new JsonObject();
        for (String[] f : NUTRIENT_FIELDS) {
            String raw = nutrientFields.get(f[0]).getText().trim().replace(',', '.');
            if (raw.isEmpty()) continue;
            try {
                double v = Double.parseDouble(raw);
                if (v < 0) throw new NumberFormatException();
                numeric.put(f[0], v);
            } catch (NumberFormatException ex) {
                step2Status.setText(f[1] + " must be a positive number.");
                return;
            }
        }
        // keep values the lookup found that have no field here
        for (String extra : new String[]{"trans-fat", "added-sugars"}) {
            Double v = draft.getObject("nutrients").getNumber(extra);
            if (v != null) numeric.put(extra, v);
        }
        if (brand.getText().isBlank()) { step2Status.setText("Brand is required."); return; }

        // a small photo can be the product image; otherwise use the one the lookup found (an https link)
        String image = draft.getString("image");
        if (!photos.isEmpty() && photos.get(0).length() <= MAX_THUMBNAIL_CHARS) image = photos.get(0);

        JsonObject payload = new JsonObject(new LinkedHashMap<>(draft.asMap()));
        payload.put("barcode", barcode.getText())
                .put("name", name.getText().trim())
                .put("brand", brand.getText().trim())
                .put("category", category.getText().trim())
                .put("servingSize", servingSize.getText().trim())
                .put("ingredientsText", ingredients.getText().trim())
                .put("nutrients", numeric)
                .put("image", image)
                .put("provenance", provenance);
        if (!(payload.get("allergensTags") instanceof JsonArray)) payload.put("allergensTags", List.of());

        save.setDisable(true);
        step2Status.setText("Saving…");
        Ui.runAsync(() -> ApiClient.get().contributeProduct(payload), product -> {
            save.setDisable(false);
            reset();
            barcode.clear();
            app.openProduct(product);
        }, err -> {
            save.setDisable(false);
            step2Status.setText(Ui.message(err));
        });
    }

    private static GridPane grid() {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(10);
        return g;
    }
}
