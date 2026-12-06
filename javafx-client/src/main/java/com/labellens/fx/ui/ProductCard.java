package com.labellens.fx.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** A clickable row: photo, name, brand, an optional note, and the health score. */
public class ProductCard extends HBox {

    public ProductCard(String image, String name, String brand, String note, Double score, Runnable onOpen) {
        super(14);
        getStyleClass().addAll("card", "product-card");
        setAlignment(Pos.CENTER_LEFT);

        Label title = Ui.label(name, "card-title");
        VBox text = new VBox(2, title, Ui.muted(brand));
        if (note != null && !note.isBlank()) text.getChildren().add(Ui.label(note, "small"));
        HBox.setHgrow(text, Priority.ALWAYS);
        text.setMaxWidth(Double.MAX_VALUE);

        getChildren().addAll(Ui.productImage(image, 64), text, Ui.scoreBadge(score, 48));
        setOnMouseClicked(e -> onOpen.run());
    }

    /** Adds controls (e.g. a Remove button) at the end of the row. */
    public ProductCard withActions(Node... actions) {
        for (Node a : actions) {
            a.setOnMouseClicked(e -> e.consume()); // don't open the product when a button is clicked
        }
        getChildren().addAll(actions);
        return this;
    }
}
