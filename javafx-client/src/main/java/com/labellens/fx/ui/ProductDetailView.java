package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.api.Session;
import com.labellens.fx.model.AllergenAnalysis;
import com.labellens.fx.model.Alternative;
import com.labellens.fx.model.DietitianOpinion;
import com.labellens.fx.model.DietitianReview;
import com.labellens.fx.model.IngredientFinding;
import com.labellens.fx.model.NutritionAnalysis;
import com.labellens.fx.model.PersonalizedAlert;
import com.labellens.fx.model.Product;
import com.labellens.fx.model.ScoreDetail;
import com.labellens.fx.model.ScorePillar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Objects;

/** Everything about one product: score, allergy check, ingredients, nutrition, alternatives and reviews. */
public class ProductDetailView extends View {

    private final BorderPane root = new BorderPane();
    private final ApiClient api = ApiClient.get();
    private final Session session = Session.get();
    private final Button favouriteButton = new Button();
    private Product product;
    private String builtForUserId;
    private boolean favourite;

    public ProductDetailView(MainWindow app, Product product) {
        super(app);
        this.product = product;
        favouriteButton.setOnAction(e -> toggleFavourite());
        build();
    }

    @Override
    public Parent getRoot() {
        return root;
    }

    @Override
    public String getTitle() {
        return product.getName();
    }

    @Override
    public void onShow() {
        String userId = session.isLoggedIn() ? session.getUser().getId() : null;
        if (!Objects.equals(userId, builtForUserId)) {
            // Signed in or out since the product was loaded: reload it for the allergy check and warnings
            Ui.runAsync(() -> api.getProduct(product.getBarcode()), p -> {
                product = p;
                build();
            }, err -> build());
        }
        refreshFavourite();
    }

    private void build() {
        builtForUserId = session.isLoggedIn() ? session.getUser().getId() : null;
        VBox top = new VBox(12, header());
        top.setPadding(new Insets(20, 20, 8, 20));
        if (product.getAllergenAnalysis() != null) top.getChildren().add(allergyBanner(product.getAllergenAnalysis()));
        else if (!session.isLoggedIn()) top.getChildren().add(signInHint());

        TabPane tabs = new TabPane(
                new Tab("Overview", scroll(overview())),
                new Tab("Score breakdown", scroll(scoreBreakdown())),
                new Tab("Ingredients check", scroll(ingredients())),
                new Tab("Nutrition", nutrition()),
                lazyTab("Healthier alternatives", this::alternatives),
                lazyTab("Dietitian", this::dietitian),
                new Tab("AI analysis", scroll(aiAnalysis())));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setPadding(new Insets(0, 12, 12, 12));

        root.setTop(top);
        root.setCenter(tabs);
    }

    // --------------------------------------------------------------- header

    private Node header() {
        NutritionAnalysis a = product.getAnalysis();
        Label name = Ui.label(product.getName(), "product-name");
        FlowPane meta = new FlowPane(6, 6,
                Ui.chip("Barcode " + product.getBarcode(), "neutral"),
                Ui.chip(product.getCategory().isEmpty() ? "Packaged food" : product.getCategory(), "neutral"),
                Ui.chip("Source: " + product.dataSourceLabel(), "neutral"));
        if (!product.getServingSize().isEmpty()) meta.getChildren().add(Ui.chip("Serving " + product.getServingSize(), "neutral"));
        if (!product.isAvailableInRegion()) meta.getChildren().add(Ui.chip("Not sold in " + product.getRegionName(), "amber"));

        updateFavouriteButton();
        VBox text = new VBox(6, name, Ui.label(product.getBrand(), "brand"), meta, favouriteButton);
        HBox.setHgrow(text, Priority.ALWAYS);

        String nova = a.getNovaGroup() == null ? "NOVA ?" : "NOVA " + a.getNovaGroup();
        String nutri = a.getNutriScoreGrade().isEmpty() ? "Nutri-Score ?" : "Nutri-Score " + a.getNutriScoreGrade();
        VBox score = new VBox(6, Ui.scoreBadge((double) a.getHealthScore(), 96),
                Ui.label("Grade " + a.getGrade(), "grade-label"), Ui.muted(nutri + "  ·  " + nova));
        score.setAlignment(Pos.CENTER);

        HBox header = new HBox(18, Ui.productImage(product.getImage(), 130), text, score);
        header.getStyleClass().add("card");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private Node allergyBanner(AllergenAnalysis a) {
        String tone = switch (a.status()) {
            case "RED" -> "red";
            case "AMBER" -> "amber";
            default -> "green";
        };
        VBox box = new VBox(4, Ui.label(a.title(), "banner-title"));
        a.matches().forEach(m -> box.getChildren().add(Ui.label("•  " + m)));
        a.warnings().forEach(w -> box.getChildren().add(Ui.label("•  " + w)));
        if (!a.disclaimer().isEmpty()) box.getChildren().add(Ui.label(a.disclaimer(), "small"));
        box.getStyleClass().addAll("banner", "banner-" + tone);
        return box;
    }

    private Node signInHint() {
        Button signIn = new Button("Sign in");
        signIn.setOnAction(e -> app.showLogin());
        HBox box = new HBox(10, Ui.label("Sign in and add your allergies in My profile to get an allergy check for this product."), signIn);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().addAll("banner", "banner-neutral");
        return box;
    }

    // ------------------------------------------------------------- favourites

    private void refreshFavourite() {
        if (!session.isLoggedIn()) {
            favourite = false;
            updateFavouriteButton();
            return;
        }
        Ui.runAsync(api::getFavorites, list -> {
            favourite = list.stream().anyMatch(f -> f.getBarcode().equals(product.getBarcode()));
            updateFavouriteButton();
        }, err -> { });
    }

    private void updateFavouriteButton() {
        favouriteButton.setText(favourite ? "★ Saved to favourites" : "☆ Save to favourites");
        favouriteButton.getStyleClass().setAll("button", favourite ? "fav-on" : "fav-off");
    }

    private void toggleFavourite() {
        if (!session.isLoggedIn() && !app.showLogin()) return;
        favouriteButton.setDisable(true);
        boolean add = !favourite;
        Ui.runAsync(() -> {
            if (add) api.addFavorite(product); else api.removeFavorite(product.getBarcode());
            return add;
        }, now -> {
            favourite = now;
            favouriteButton.setDisable(false);
            updateFavouriteButton();
        }, err -> {
            favouriteButton.setDisable(false);
            Ui.showError(err);
        });
    }

    // ---------------------------------------------------------------- tabs

    private Node overview() {
        NutritionAnalysis a = product.getAnalysis();
        VBox box = page();

        List<PersonalizedAlert> alerts = product.getAlerts();
        if (!alerts.isEmpty()) {
            VBox list = new VBox(8);
            for (PersonalizedAlert al : alerts) {
                String tone = switch (al.type()) {
                    case "danger" -> "red";
                    case "warning" -> "amber";
                    case "positive" -> "green";
                    default -> "neutral";
                };
                VBox item = new VBox(2, Ui.label(al.title(), "banner-title"), Ui.label(al.description()));
                if (!al.guideline().isEmpty()) item.getChildren().add(Ui.label(al.guideline(), "small"));
                item.getStyleClass().addAll("banner", "banner-" + tone);
                list.getChildren().add(item);
            }
            box.getChildren().add(Ui.card(Ui.heading("For you"), list));
        }

        HBox lists = new HBox(16,
                grow(Ui.card(Ui.heading("Good points"),
                        a.getPositives().isEmpty() ? Ui.muted("None found.") : Ui.bullets(a.getPositives()))),
                grow(Ui.card(Ui.heading("Concerns"),
                        a.getConcerns().isEmpty() ? Ui.muted("None found.") : Ui.bullets(a.getConcerns()))));
        box.getChildren().add(lists);

        VBox ingredients = Ui.card(Ui.heading("Ingredients"),
                Ui.label(product.getIngredientsText().isEmpty() ? "No ingredients list on record." : product.getIngredientsText()));
        if (!product.getAllergensTags().isEmpty()) {
            ingredients.getChildren().addAll(Ui.label("Contains", "subheading"),
                    Ui.chips(product.getAllergensTags().stream().map(Ui::tag).toList(), "red"));
        }
        if (!product.getTracesTags().isEmpty()) {
            ingredients.getChildren().addAll(Ui.label("May contain traces of", "subheading"),
                    Ui.chips(product.getTracesTags().stream().map(Ui::tag).toList(), "amber"));
        }
        box.getChildren().add(ingredients);
        box.getChildren().add(Ui.muted("General information, not medical advice. Always check the physical pack, especially for allergens."));
        return box;
    }

    private Node scoreBreakdown() {
        NutritionAnalysis a = product.getAnalysis();
        VBox box = page();
        box.getChildren().add(Ui.card(Ui.heading("How is this calculated?"),
                Ui.label(a.getFormula().isEmpty()
                        ? "60% nutrition quality (Nutri-Score 2023), 20% processing level (NOVA), 20% ingredient & additive safety."
                        : a.getFormula()),
                Ui.muted("Data completeness: " + a.getDataCompleteness())));

        for (ScorePillar p : a.getPillars()) {
            ProgressBar bar = new ProgressBar(p.score() / 100.0);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add("bar-" + Ui.gradeOf(p.score()));
            HBox title = new HBox(10, Ui.heading(p.label()), spacer(),
                    Ui.label(Math.round(p.score()) + "/100  ×  " + Math.round(p.weight())
                            + "%  =  " + Ui.num(p.contribution()) + " pts", "strong"));
            title.setAlignment(Pos.CENTER_LEFT);
            VBox card = Ui.card(title, bar, Ui.muted(p.summary()));
            for (ScoreDetail d : p.details()) {
                String sign = d.points() > 0 ? "+" : "";
                Label pts = Ui.label(d.kind().equals("info") ? "" : sign + Ui.num(d.points()),
                        d.points() < 0 ? "neg" : d.points() > 0 ? "pos" : "muted");
                pts.setMinWidth(50);
                VBox labelBox = new VBox(Ui.label(d.label() + (d.value().isEmpty() ? "" : ":  " + d.value())));
                if (!d.note().isEmpty()) labelBox.getChildren().add(Ui.label(d.note(), "small"));
                HBox.setHgrow(labelBox, Priority.ALWAYS);
                card.getChildren().add(new HBox(10, labelBox, pts));
            }
            box.getChildren().add(card);
        }
        if (!a.getMissingDataNotes().isEmpty()) {
            box.getChildren().add(Ui.card(Ui.heading("Missing label data (treated as neutral)"), Ui.bullets(a.getMissingDataNotes())));
        }
        if (a.getNovaGroup() != null) {
            box.getChildren().add(Ui.card(Ui.heading("Processing: NOVA " + a.getNovaGroup()), Ui.label(a.getNovaDescription())));
        }
        return box;
    }

    private Node ingredients() {
        VBox box = page();
        List<IngredientFinding> findings = product.getAnalysis().getFindings();
        if (findings.isEmpty()) {
            box.getChildren().add(Ui.card(Ui.heading("No additives or ingredients of concern found"),
                    Ui.muted("Checked against EFSA, WHO, IARC and FDA evaluations.")));
            return box;
        }
        box.getChildren().add(Ui.muted(findings.size() + " additive(s) / ingredient(s) matched against EFSA, WHO, IARC and FDA evaluations."));
        for (IngredientFinding f : findings) {
            String tone = switch (f.risk()) {
                case "high" -> "red";
                case "moderate" -> "amber";
                case "low" -> "yellow";
                default -> "green";
            };
            HBox title = new HBox(10, Ui.label(f.displayName(), "card-title"), spacer(),
                    Ui.chip(Ui.capitalize(f.risk()) + " concern", tone));
            title.setAlignment(Pos.CENTER_LEFT);
            VBox card = Ui.card(title);
            if (!f.function().isEmpty()) card.getChildren().add(Ui.muted(Ui.capitalize(f.function())));
            card.getChildren().add(Ui.label(f.summary()));
            if (!f.source().isEmpty()) card.getChildren().add(Ui.label("Source: " + f.source(), "small"));
            box.getChildren().add(card);
        }
        return box;
    }

    /** Row of the nutrition table. */
    public record NutrientRow(String nutrient, String amount) {
        public String getNutrient() { return nutrient; }
        public String getAmount() { return amount; }
    }

    private Node nutrition() {
        String[][] rows = {
                {"energy-kcal", "Energy", "kcal"}, {"fat", "Total fat", "g"}, {"saturated-fat", "Saturated fat", "g"},
                {"trans-fat", "Trans fat", "g"}, {"carbohydrates", "Carbohydrates", "g"}, {"sugars", "Sugars", "g"},
                {"added-sugars", "Added sugars", "g"}, {"fiber", "Fibre", "g"}, {"proteins", "Protein", "g"},
                {"salt", "Salt", "g"}, {"sodium", "Sodium", "g"}};
        TableView<NutrientRow> table = new TableView<>();
        TableColumn<NutrientRow, String> c1 = new TableColumn<>("Nutrient");
        c1.setCellValueFactory(new PropertyValueFactory<>("nutrient"));
        TableColumn<NutrientRow, String> c2 = new TableColumn<>("Per 100 g / 100 ml");
        c2.setCellValueFactory(new PropertyValueFactory<>("amount"));
        table.getColumns().add(c1);
        table.getColumns().add(c2);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        for (String[] r : rows) {
            Double v = product.nutrient(r[0]);
            if (v != null) table.getItems().add(new NutrientRow(r[1], Ui.num(v) + " " + r[2]));
        }
        table.setPlaceholder(new Label("No nutrition table on record."));
        VBox box = new VBox(10, table, Ui.muted("Values from the product label. Sodium = salt ÷ 2.5."));
        VBox.setVgrow(table, Priority.ALWAYS);
        box.setPadding(new Insets(16, 8, 8, 8));
        return box;
    }

    private Node alternatives() {
        VBox box = page();
        box.getChildren().add(loading("Finding healthier products in the same category…"));
        Ui.runAsync(() -> api.getAlternatives(product.getBarcode()), res -> {
            box.getChildren().clear();
            if (!res.explanation().isEmpty()) box.getChildren().add(Ui.muted(res.explanation()));
            if (res.items().isEmpty()) {
                box.getChildren().add(Ui.card(Ui.heading("No healthier alternatives found"),
                        Ui.muted("This may already be one of the better choices in its category, or there isn't enough data.")));
            }
            for (Alternative alt : res.items()) {
                Product p = alt.product();
                String diff = alt.scoreDifference() > 0 ? "+" + Math.round(alt.scoreDifference()) + " points.  " : "";
                ProductCard card = new ProductCard(p.getImage(), "#" + alt.rank() + "  " + p.getName(), p.getBrand(),
                        diff + alt.whyBetter() + (alt.tradeOffs().isEmpty() ? "" : "\nTrade-offs: " + String.join("; ", alt.tradeOffs())),
                        (double) p.getAnalysis().getHealthScore(), () -> app.openProduct(p));
                box.getChildren().add(card);
            }
        }, err -> box.getChildren().setAll(Ui.label(Ui.message(err), "error-text")));
        return box;
    }

    private Node dietitian() {
        VBox box = page();
        VBox opinionBox = new VBox(loading("Asking the dietitian…"));
        VBox reviewsBox = new VBox(10, loading("Loading reviews…"));
        box.getChildren().addAll(opinionBox, Ui.heading("Reviews by registered dietitians"), reviewsBox);

        Ui.runAsync(() -> api.getDietitianOpinion(product.getBarcode()), op -> opinionBox.getChildren().setAll(opinionCard(op)),
                err -> opinionBox.getChildren().setAll(Ui.label(Ui.message(err), "error-text")));
        Ui.runAsync(() -> api.getProductReviews(product.getBarcode()), reviews -> {
            reviewsBox.getChildren().clear();
            if (reviews.isEmpty()) reviewsBox.getChildren().add(Ui.muted("No dietitian has reviewed this product yet."));
            for (DietitianReview r : reviews) reviewsBox.getChildren().add(reviewCard(r));
        }, err -> reviewsBox.getChildren().setAll(Ui.label(Ui.message(err), "error-text")));
        return box;
    }

    static String verdictTone(String verdict) {
        return switch (verdict) {
            case "everyday" -> "green";
            case "occasional" -> "yellow";
            case "rarely" -> "amber";
            default -> "red";
        };
    }

    private Node opinionCard(DietitianOpinion op) {
        HBox title = new HBox(10, Ui.heading("Dietitian's verdict"), spacer(),
                Ui.chip(op.verdictLabel().isEmpty() ? Ui.capitalize(op.verdict()) : op.verdictLabel(), verdictTone(op.verdict())));
        title.setAlignment(Pos.CENTER_LEFT);
        VBox card = Ui.card(title, Ui.label(op.summary()));
        if (!op.portionAdvice().isEmpty()) card.getChildren().addAll(Ui.label("Portion", "subheading"), Ui.label(op.portionAdvice()));
        if (!op.goodFor().isEmpty()) card.getChildren().addAll(Ui.label("Good for", "subheading"), Ui.chips(op.goodFor(), "green"));
        if (!op.watchOuts().isEmpty()) card.getChildren().addAll(Ui.label("Watch out for", "subheading"), Ui.bullets(op.watchOuts()));
        if (!op.pairingTips().isEmpty()) card.getChildren().addAll(Ui.label("Pairing tips", "subheading"), Ui.bullets(op.pairingTips()));
        card.getChildren().add(Ui.label((op.source().equals("ai") ? "Written by AI. " : "Based on rules. ") + op.disclaimer(), "small"));
        return card;
    }

    static Node reviewCard(DietitianReview r) {
        HBox title = new HBox(10, Ui.label(r.dietitianName(), "card-title"),
                Ui.muted(r.credentials().isEmpty() ? "" : "Reg. " + r.credentials()), spacer(),
                Ui.label(r.stars(), "stars"), Ui.chip(Ui.capitalize(r.verdict()), verdictTone(r.verdict())));
        title.setAlignment(Pos.CENTER_LEFT);
        VBox card = Ui.card(title, Ui.label(r.comment()));
        if (!r.suitableFor().isEmpty()) card.getChildren().add(Ui.chips(r.suitableFor(), "neutral"));
        return card;
    }

    private Node aiAnalysis() {
        VBox box = page();
        Label result = Ui.label("");
        Button run = new Button("Ask the AI food scientist");
        run.getStyleClass().add("primary-button");
        run.setOnAction(e -> {
            run.setDisable(true);
            result.setText("Analysing… this can take a few seconds.");
            Ui.runAsync(() -> api.getAiInsights(product), text -> {
                result.setText(text.replace("**", ""));
                run.setDisable(false);
            }, err -> {
                result.setText(Ui.message(err));
                run.setDisable(false);
            });
        });
        box.getChildren().add(Ui.card(Ui.heading("AI food-scientist analysis"),
                Ui.muted("Plain-English explanation of the nutrition, additive codes and how often to eat this. Needs GEMINI_API_KEY on the server."),
                run, result));
        return box;
    }

    // -------------------------------------------------------------- helpers

    /** A tab whose content is built the first time it is opened (so API calls happen only when needed). */
    private Tab lazyTab(String title, java.util.function.Supplier<Node> builder) {
        Tab tab = new Tab(title);
        tab.selectedProperty().addListener((obs, was, is) -> {
            if (is && tab.getContent() == null) tab.setContent(scroll(builder.get()));
        });
        return tab;
    }

    private static VBox page() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(16, 8, 16, 8));
        return box;
    }

    private static ScrollPane scroll(Node node) {
        ScrollPane sp = new ScrollPane(node);
        sp.setFitToWidth(true);
        return sp;
    }

    private static Node loading(String text) {
        ProgressIndicator pi = new ProgressIndicator();
        pi.setMaxSize(24, 24);
        HBox row = new HBox(10, pi, Ui.muted(text));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static javafx.scene.layout.Region spacer() {
        javafx.scene.layout.Region r = new javafx.scene.layout.Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private static VBox grow(VBox box) {
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setPrefWidth(400);
        return box;
    }
}
