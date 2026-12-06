package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.model.SavedItem;

import java.util.List;

/** Products the user looked up recently (recorded by the server on each barcode lookup). */
public class HistoryView extends SavedItemsView {

    public HistoryView(MainWindow app) {
        super(app);
    }

    @Override
    public String getTitle() {
        return "History";
    }

    @Override
    protected List<SavedItem> load() throws Exception {
        return ApiClient.get().getHistory();
    }

    @Override
    protected String emptyText() {
        return "Nothing here yet. Products you open while signed in appear here.";
    }

    @Override
    protected String noteFor(SavedItem item) {
        return "Viewed " + item.getDay() + "  ·  barcode " + item.getBarcode();
    }
}
