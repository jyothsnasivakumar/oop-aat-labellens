package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.api.Session;
import com.labellens.fx.model.DietitianReview;
import com.labellens.fx.model.Product;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Arrays;
import java.util.List;

/** For registered dietitians: write, edit and delete product reviews. */
public class DietitianView extends View {

    private final VBox page = new VBox(16);
    private final ScrollPane scroll = new ScrollPane(page);
    private final TextField barcode = new TextField();
    private final Label productLabel = new Label("No product loaded");
    private final ComboBox<String> verdict = new ComboBox<>();
    private final Spinner<Integer> rating = new Spinner<>(1, 5, 4);
    private final TextArea comment = new TextArea();
    private final TextField suitableFor = new TextField();
    private final Label status = new Label();
    private final VBox myReviews = new VBox(10);
    private Product loaded;

    public DietitianView(MainWindow app) {
        super(app);
        page.setPadding(new Insets(20));
        scroll.setFitToWidth(true);
        verdict.getItems().addAll(DietitianReview.VERDICTS);
        verdict.setValue("occasional");
        comment.setPromptText("Your feedback for shoppers (at least 10 characters)");
        comment.setPrefRowCount(4);
        comment.setWrapText(true);
        suitableFor.setPromptText("Suitable for, separated by commas (e.g. kids, diabetics, athletes)");
        barcode.setPromptText("Product barcode");
        productLabel.getStyleClass().add("muted");

        Button load = new Button("Load product");
        load.setOnAction(e -> loadProduct(barcode.getText().trim()));
        barcode.setOnAction(e -> loadProduct(barcode.getText().trim()));
        HBox.setHgrow(barcode, Priority.ALWAYS);
        Button save = new Button("Save review");
        save.getStyleClass().add("primary-button");
        save.setOnAction(e -> save());

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Verdict"), verdict);
        form.addRow(1, new Label("Rating (1–5)"), rating);
        form.addRow(2, new Label("Comment"), comment);
        form.addRow(3, new Label("Suitable for"), suitableFor);
        GridPane.setHgrow(comment, Priority.ALWAYS);

        HBox actions = new HBox(12, save, status);
        actions.setAlignment(Pos.CENTER_LEFT);
        page.getChildren().addAll(
                Ui.card(Ui.heading("Write or update a review"),
                        Ui.muted("Saving again for the same product replaces your earlier review."),
                        new HBox(8, barcode, load), productLabel, form, actions),
                Ui.heading("My reviews"), myReviews);
    }

    @Override
    public Parent getRoot() {
        return scroll;
    }

    @Override
    public String getTitle() {
        return "Dietitian portal";
    }

    @Override
    public void onShow() {
        if (Session.get().getUser() == null || !Session.get().getUser().isDietitian()) {
            myReviews.getChildren().setAll(Ui.muted("Sign in with a dietitian account to use the portal."));
            return;
        }
        loadMyReviews();
    }

    private void loadProduct(String code) {
        if (code.isEmpty()) return;
        productLabel.setText("Loading…");
        Ui.runAsync(() -> ApiClient.get().getProduct(code), p -> {
            loaded = p;
            productLabel.setText(p.getName() + " — " + p.getBrand() + "  (health score " + p.getAnalysis().getHealthScore() + ")");
        }, err -> {
            loaded = null;
            productLabel.setText(Ui.message(err));
        });
    }

    private void save() {
        if (loaded == null) { status.setText("Load a product first."); return; }
        if (comment.getText().trim().length() < 10) { status.setText("Please write at least 10 characters."); return; }
        List<String> tags = Arrays.stream(suitableFor.getText().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        status.setText("Saving…");
        Ui.runAsync(() -> {
            ApiClient.get().saveReview(loaded.getBarcode(), verdict.getValue(), rating.getValue(), comment.getText().trim(), tags);
            return true;
        }, ok -> {
            status.setText("Review saved.");
            loadMyReviews();
        }, err -> status.setText(Ui.message(err)));
    }

    private void loadMyReviews() {
        myReviews.getChildren().setAll(Ui.muted("Loading…"));
        Ui.runAsync(() -> ApiClient.get().getMyReviews(), reviews -> {
            myReviews.getChildren().clear();
            if (reviews.isEmpty()) myReviews.getChildren().add(Ui.muted("You haven't reviewed any products yet."));
            for (DietitianReview r : reviews) {
                Button edit = new Button("Edit");
                edit.setOnAction(e -> edit(r));
                Button open = new Button("Open product");
                open.setOnAction(e -> app.openProduct(r.barcode()));
                Button delete = new Button("Delete");
                delete.getStyleClass().add("danger-button");
                delete.setOnAction(e -> Ui.runAsync(() -> {
                    ApiClient.get().deleteReview(r.barcode());
                    return true;
                }, ok -> loadMyReviews()));
                VBox card = (VBox) ProductDetailView.reviewCard(r);
                card.getChildren().add(0, Ui.label(r.productName() + " — " + r.brand(), "card-title"));
                card.getChildren().add(new HBox(8, edit, open, delete));
                myReviews.getChildren().add(card);
            }
        }, err -> myReviews.getChildren().setAll(Ui.label(Ui.message(err), "error-text")));
    }

    private void edit(DietitianReview r) {
        barcode.setText(r.barcode());
        loadProduct(r.barcode());
        verdict.setValue(r.verdict());
        rating.getValueFactory().setValue(Math.max(1, Math.min(5, r.rating())));
        comment.setText(r.comment());
        suitableFor.setText(String.join(", ", r.suitableFor()));
        scroll.setVvalue(0);
    }
}
