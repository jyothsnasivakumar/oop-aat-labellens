package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.api.ApiException;
import com.labellens.fx.model.Option;
import com.labellens.fx.model.Product;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/** Search products by name, or look one up by its barcode digits. */
public class SearchView extends View {

    private final VBox root = new VBox(16);
    private final TextField queryField = new TextField();
    private final TextField barcodeField = new TextField();
    private final ToggleGroup filterGroup = new ToggleGroup();
    private final VBox results = new VBox(10);
    private final Label status = new Label();
    private final ProgressIndicator spinner = new ProgressIndicator();
    private String lastQuery = "";

    private final ScrollPane scroll = new ScrollPane(root);

    public SearchView(MainWindow app) {
        super(app);
        scroll.setFitToWidth(true);

        // name search
        queryField.setPromptText("Search a product, e.g. Maggi, oats, cola…");
        HBox.setHgrow(queryField, Priority.ALWAYS);
        Button searchBtn = new Button("Search");
        searchBtn.getStyleClass().add("primary-button");
        searchBtn.setDefaultButton(true);
        searchBtn.setOnAction(e -> search(queryField.getText()));
        queryField.setOnAction(e -> search(queryField.getText()));

        FlowPane filters = new FlowPane(6, 6);
        for (Option f : Option.SEARCH_FILTERS) {
            ToggleButton t = new ToggleButton(f.label());
            t.setUserData(f.id());
            t.getStyleClass().add("filter-toggle");
            t.setToggleGroup(filterGroup);
            if (f.id().equals("all")) t.setSelected(true);
            t.setOnAction(e -> {
                t.setSelected(true);
                if (!lastQuery.isEmpty()) search(lastQuery);
            });
            filters.getChildren().add(t);
        }

        VBox searchCard = Ui.card(Ui.heading("Search by name"), new HBox(8, queryField, searchBtn),
                Ui.muted("Sort results by:"), filters);

        // barcode lookup
        barcodeField.setPromptText("Barcode digits, e.g. 8901058862392");
        HBox.setHgrow(barcodeField, Priority.ALWAYS);
        barcodeField.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,14}") ? change : null));
        Button lookupBtn = new Button("Look up");
        lookupBtn.setOnAction(e -> lookupBarcode());
        barcodeField.setOnAction(e -> lookupBarcode());
        VBox barcodeCard = Ui.card(Ui.heading("Enter a barcode"),
                Ui.muted("Type the digits under the barcode on the pack (EAN-13, EAN-8 or UPC)."),
                new HBox(8, barcodeField, lookupBtn));

        HBox inputs = new HBox(16, searchCard, barcodeCard);
        HBox.setHgrow(searchCard, Priority.ALWAYS);
        barcodeCard.setPrefWidth(380);
        barcodeCard.setMinWidth(320);

        spinner.setMaxSize(28, 28);
        spinner.setVisible(false);
        status.getStyleClass().add("muted");
        HBox statusRow = new HBox(10, spinner, status);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        root.getChildren().addAll(inputs, statusRow, results);
        root.setPadding(new Insets(20));
        showWelcome();
    }

    @Override
    public Parent getRoot() {
        return scroll;
    }

    @Override
    public String getTitle() {
        return "Search & scan";
    }

    private void showWelcome() {
        results.getChildren().setAll(Ui.card(
                Ui.heading("How it works"),
                Ui.bullets(List.of(
                        "Search by name or type a barcode to get a health score (0–100) built from the real label.",
                        "The score is 60% Nutri-Score nutrition, 20% NOVA processing level and 20% ingredient safety.",
                        "Sign in and fill in your profile to get allergy alerts and warnings for your diet and health.",
                        "Each product shows healthier alternatives from the same category."))));
    }

    private String selectedFilter() {
        return filterGroup.getSelectedToggle() == null ? "all" : (String) filterGroup.getSelectedToggle().getUserData();
    }

    private void search(String query) {
        if (query == null || query.isBlank()) return;
        lastQuery = query.trim();
        setBusy(true, "Searching for \"" + lastQuery + "\"…");
        Ui.runAsync(() -> ApiClient.get().search(lastQuery, selectedFilter()), this::showResults, err -> {
            setBusy(false, Ui.message(err));
            results.getChildren().clear();
        });
    }

    private void showResults(List<Product> products) {
        setBusy(false, products.isEmpty()
                ? "No products found for \"" + lastQuery + "\". Try another name or type the barcode."
                : products.size() + " result" + (products.size() == 1 ? "" : "s") + " for \"" + lastQuery + "\"");
        results.getChildren().clear();
        for (Product p : products) {
            String note = p.getCategory() + (p.isAvailableInRegion() ? "" : "  ·  not sold in " + p.getRegionName());
            results.getChildren().add(new ProductCard(p.getImage(), p.getName(), p.getBrand(), note,
                    (double) p.getAnalysis().getHealthScore(), () -> app.openProduct(p)));
        }
    }

    private void lookupBarcode() {
        String code = barcodeField.getText().trim();
        if (code.length() < 6) {
            status.setText("A barcode has at least 6 digits.");
            return;
        }
        setBusy(true, "Looking up " + code + "…");
        Ui.runAsync(() -> ApiClient.get().getProduct(code), p -> {
            setBusy(false, "");
            app.openProduct(p);
        }, err -> {
            if (err instanceof ApiException api && api.getStatus() == 404) {
                setBusy(false, "");
                Button add = new Button("Add this product");
                add.getStyleClass().add("primary-button");
                add.setOnAction(e -> app.openAddProduct(code));
                results.getChildren().setAll(Ui.card(
                        Ui.heading("Barcode " + code + " isn't in any database yet"),
                        Ui.label("You can add it: LabelLens reads label photos, matches the name on Open Food Facts "
                                + "or searches the web, and you check the details before saving."),
                        add));
            } else {
                setBusy(false, Ui.message(err));
            }
        });
    }

    private void setBusy(boolean busy, String text) {
        spinner.setVisible(busy);
        status.setText(text);
    }
}
