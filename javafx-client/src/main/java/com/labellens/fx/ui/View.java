package com.labellens.fx.ui;

import javafx.scene.Parent;

/**
 * Base class for every screen shown in the main window. Each subclass builds its own
 * layout and can reload its data in {@link #onShow()} each time it is displayed.
 */
public abstract class View {

    protected final MainWindow app;

    protected View(MainWindow app) {
        this.app = app;
    }

    /** The root node of this screen. */
    public abstract Parent getRoot();

    /** Title shown above the screen. */
    public abstract String getTitle();

    /** Called every time the view is displayed. */
    public void onShow() { }
}
