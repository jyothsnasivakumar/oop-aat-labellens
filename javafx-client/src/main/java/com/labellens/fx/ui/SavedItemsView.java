package com.labellens.fx.ui;

import com.labellens.fx.api.Session;
import com.labellens.fx.model.SavedItem;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * A list of saved products for the signed-in user. Subclasses say where the list comes
 * from and what extra controls each row has ({@link FavoritesView}, {@link HistoryView}).
 */
public abstract class SavedItemsView extends View {

    private final VBox list = new VBox(10);
    private final ScrollPane scroll = new ScrollPane(list);

    protected SavedItemsView(MainWindow app) {
        super(app);
        list.setPadding(new Insets(20));
        scroll.setFitToWidth(true);
    }

    /** Loads the items from the API (runs on a background thread). */
    protected abstract List<SavedItem> load() throws Exception;

    /** Text shown when the list is empty. */
    protected abstract String emptyText();

    /** Note under the product name, e.g. the date. */
    protected abstract String noteFor(SavedItem item);

    /** Extra controls at the end of a row; none by default. */
    protected Button[] actionsFor(SavedItem item) {
        return new Button[0];
    }

    @Override
    public Parent getRoot() {
        return scroll;
    }

    @Override
    public void onShow() {
        reload();
    }

    protected void reload() {
        if (!Session.get().isLoggedIn()) {
            Button signIn = new Button("Sign in");
            signIn.getStyleClass().add("primary-button");
            signIn.setOnAction(e -> app.showLogin());
            list.getChildren().setAll(Ui.card(Ui.heading("Sign in to see this list"), signIn));
            return;
        }
        list.getChildren().setAll(Ui.muted("Loading…"));
        Ui.runAsync(this::load, items -> {
            list.getChildren().clear();
            if (items.isEmpty()) list.getChildren().add(Ui.card(Ui.muted(emptyText())));
            for (SavedItem item : items) {
                list.getChildren().add(new ProductCard(item.getImage(), item.getName(), item.getBrand(),
                        noteFor(item), item.getHealthScore(), () -> app.openProduct(item.getBarcode()))
                        .withActions(actionsFor(item)));
            }
        }, err -> list.getChildren().setAll(Ui.label(Ui.message(err), "error-text")));
    }
}
