package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.api.Session;
import com.labellens.fx.model.Product;
import com.labellens.fx.model.Region;
import com.labellens.fx.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The application frame: a sidebar for navigation, a top bar with the region and account,
 * and a content area that shows one {@link View} at a time (with a Back history).
 */
public class MainWindow {

    private final Stage stage;
    private final Session session = Session.get();
    private final BorderPane root = new BorderPane();
    private final BorderPane content = new BorderPane();
    private final Label viewTitle = new Label();
    private final Button backButton = new Button("← Back");
    private final Label accountLabel = new Label();
    private final Button accountButton = new Button();
    private final ToggleGroup navGroup = new ToggleGroup();
    private final ToggleButton dietitianNav;
    private ToggleButton searchNav;
    private final ComboBox<Region> regionBox = new ComboBox<>();
    private final Deque<View> history = new ArrayDeque<>();
    private View current;

    // Screens reached from the sidebar are created once and reused
    private final SearchView searchView;
    private final FavoritesView favoritesView;
    private final HistoryView historyView;
    private final ProfileView profileView;
    private final AddProductView addProductView;
    private final DietitianView dietitianView;

    public MainWindow(Stage stage) {
        this.stage = stage;
        searchView = new SearchView(this);
        favoritesView = new FavoritesView(this);
        historyView = new HistoryView(this);
        profileView = new ProfileView(this);
        addProductView = new AddProductView(this);
        dietitianView = new DietitianView(this);

        VBox sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");
        Label logo = new Label("LabelLens");
        logo.getStyleClass().add("logo");
        Label tagline = new Label("know what's in your food");
        tagline.getStyleClass().add("tagline");
        VBox brand = new VBox(0, logo, tagline);
        brand.setPadding(new Insets(0, 0, 18, 4));

        dietitianNav = navButton("Dietitian portal", dietitianView);
        dietitianNav.setVisible(false);
        dietitianNav.setManaged(false);
        Button settings = new Button("Server settings");
        settings.getStyleClass().add("nav-link");
        settings.setOnAction(e -> new SettingsDialog(stage).showAndWait());
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        sidebar.getChildren().addAll(brand,
                searchNav = navButton("Search & scan", searchView),
                navButton("Favourites", favoritesView),
                navButton("History", historyView),
                navButton("My profile", profileView),
                navButton("Add a product", addProductView),
                dietitianNav,
                spacer, settings);

        // top bar
        backButton.getStyleClass().add("ghost-button");
        backButton.setOnAction(e -> goBack());
        viewTitle.getStyleClass().add("view-title");
        regionBox.getItems().addAll(Region.ALL);
        regionBox.setValue(Region.byCode(session.getRegion()));
        regionBox.setOnAction(e -> session.setRegion(regionBox.getValue().code()));
        Label regionLabel = new Label("Region");
        regionLabel.getStyleClass().add("muted");
        accountLabel.getStyleClass().add("muted");
        accountButton.setOnAction(e -> {
            if (session.isLoggedIn()) session.signOut();
            else showLogin();
        });
        javafx.scene.layout.Region grow = new javafx.scene.layout.Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox topBar = new HBox(10, backButton, viewTitle, grow, regionLabel, regionBox, accountLabel, accountButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("top-bar");

        content.setTop(topBar);
        content.getStyleClass().add("content");
        root.setLeft(sidebar);
        root.setCenter(content);

        session.addListener(this::refreshAccount);
        refreshAccount();
    }

    public Parent getRoot() {
        return root;
    }

    public Stage getStage() {
        return stage;
    }

    /** Shows the first screen and restores the saved login, if any. */
    public void start() {
        searchNav.setSelected(true);
        showRoot(searchView);
        if (session.getToken() != null) {
            Ui.runAsync(() -> ApiClient.get().getMe(), session::setUser, err -> session.signOut());
        }
    }

    private ToggleButton navButton(String text, View view) {
        ToggleButton b = new ToggleButton(text);
        b.getStyleClass().add("nav-button");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setToggleGroup(navGroup);
        b.setOnAction(e -> {
            b.setSelected(true); // keep one item selected
            showRoot(view);
        });
        return b;
    }

    private void refreshAccount() {
        User user = session.getUser();
        if (user == null) {
            accountLabel.setText("Not signed in");
            accountButton.setText("Sign in");
        } else {
            accountLabel.setText(user.getName() + (user.isDietitian() ? " (dietitian)" : ""));
            accountButton.setText("Sign out");
        }
        regionBox.setValue(Region.byCode(session.getRegion()));
        boolean dietitian = user != null && user.isDietitian();
        dietitianNav.setVisible(dietitian);
        dietitianNav.setManaged(dietitian);
        if (current != null) current.onShow();
    }

    // ------------------------------------------------------------ navigation

    /** Shows a sidebar screen and clears the Back history. */
    public void showRoot(View view) {
        history.clear();
        display(view);
    }

    /** Opens a screen on top of the current one; Back returns to it. */
    public void push(View view) {
        if (current != null) history.push(current);
        display(view);
    }

    public void goBack() {
        if (!history.isEmpty()) display(history.pop());
    }

    public void openProduct(Product product) {
        push(new ProductDetailView(this, product));
    }

    /** Loads a product by barcode, then opens it. */
    public void openProduct(String barcode) {
        Ui.runAsync(() -> ApiClient.get().getProduct(barcode), this::openProduct);
    }

    public void openAddProduct(String barcode) {
        addProductView.prefill(barcode);
        push(addProductView);
    }

    /** Opens the sign-in dialog; returns true if the user signed in. */
    public boolean showLogin() {
        return new AuthDialog(stage).showAndWait().orElse(false);
    }

    private void display(View view) {
        current = view;
        viewTitle.setText(view.getTitle());
        backButton.setVisible(!history.isEmpty());
        backButton.setManaged(!history.isEmpty());
        content.setCenter(view.getRoot());
        view.onShow();
    }
}
