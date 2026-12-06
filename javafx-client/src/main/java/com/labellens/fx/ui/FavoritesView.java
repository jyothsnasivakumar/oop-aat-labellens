package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.model.SavedItem;
import javafx.scene.control.Button;

import java.util.List;

/** Products the user saved as favourites, with a Remove button on each. */
public class FavoritesView extends SavedItemsView {

    public FavoritesView(MainWindow app) {
        super(app);
    }

    @Override
    public String getTitle() {
        return "Favourites";
    }

    @Override
    protected List<SavedItem> load() throws Exception {
        return ApiClient.get().getFavorites();
    }

    @Override
    protected String emptyText() {
        return "No favourites yet. Open a product and click \"Save to favourites\".";
    }

    @Override
    protected String noteFor(SavedItem item) {
        return "Saved " + item.getDay() + (item.getNotes().isEmpty() ? "" : "  ·  " + item.getNotes());
    }

    @Override
    protected Button[] actionsFor(SavedItem item) {
        Button remove = new Button("Remove");
        remove.getStyleClass().add("danger-button");
        remove.setOnAction(e -> Ui.runAsync(() -> {
            ApiClient.get().removeFavorite(item.getBarcode());
            return true;
        }, ok -> reload()));
        return new Button[]{remove};
    }
}
