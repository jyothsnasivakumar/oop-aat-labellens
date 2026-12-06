package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.api.Session;
import com.labellens.fx.model.Option;
import com.labellens.fx.model.Region;
import com.labellens.fx.model.User;
import com.labellens.fx.model.UserProfile;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

/** Edit allergies, diets, goals, health conditions and region. */
public class ProfileView extends View {

    private final VBox page = new VBox(16);
    private final ScrollPane scroll = new ScrollPane(page);
    private final Map<String, CheckBox> allergyBoxes = new LinkedHashMap<>();
    private final Map<String, CheckBox> dietBoxes = new LinkedHashMap<>();
    private final Map<String, CheckBox> goalBoxes = new LinkedHashMap<>();
    private final Map<String, CheckBox> conditionBoxes = new LinkedHashMap<>();
    private final TextField otherAllergies = new TextField();
    private final ComboBox<Region> regionBox = new ComboBox<>();
    private final Label status = new Label();

    public ProfileView(MainWindow app) {
        super(app);
        page.setPadding(new Insets(20));
        scroll.setFitToWidth(true);
        regionBox.getItems().addAll(Region.ALL);
        otherAllergies.setPromptText("Other allergies, separated by commas (e.g. kiwi, lupin)");
    }

    @Override
    public Parent getRoot() {
        return scroll;
    }

    @Override
    public String getTitle() {
        return "My profile";
    }

    @Override
    public void onShow() {
        User user = Session.get().getUser();
        if (user == null) {
            Button signIn = new Button("Sign in");
            signIn.getStyleClass().add("primary-button");
            signIn.setOnAction(e -> app.showLogin());
            page.getChildren().setAll(Ui.card(Ui.heading("Sign in to set up your profile"),
                    Ui.label("Your allergies, diets, goals and health conditions are used to personalise every product."), signIn));
            return;
        }
        build(user);
    }

    private void build(User user) {
        UserProfile p = user.getProfile();
        List<String> knownAllergies = Option.ALLERGIES.stream().map(Option::id).toList();
        List<String> other = p.getAllergies().stream().filter(a -> !knownAllergies.contains(a)).toList();
        otherAllergies.setText(String.join(", ", other));
        regionBox.setValue(Region.byCode(p.getRegion().isEmpty() ? Session.get().getRegion() : p.getRegion()));
        status.setText("");

        Button save = new Button("Save profile");
        save.getStyleClass().add("primary-button");
        save.setOnAction(e -> save(save));

        String who = user.getName() + "  ·  " + user.getEmail()
                + (user.isDietitian() ? "  ·  Dietitian (reg. " + user.getCredentials() + ")" : "");
        page.getChildren().setAll(
                Ui.card(Ui.heading("Account"), Ui.label(who)),
                Ui.card(Ui.heading("Allergies"), Ui.muted("Products are flagged red (contains), amber (may contain) or green."),
                        checkGrid(Option.ALLERGIES, p.getAllergies(), allergyBoxes), otherAllergies),
                Ui.card(Ui.heading("Diet"), checkGrid(Option.DIETS, p.getDietaryPreferences(), dietBoxes)),
                Ui.card(Ui.heading("Goals"), checkGrid(Option.GOALS, p.getGoals(), goalBoxes)),
                Ui.card(Ui.heading("Health conditions"), checkGrid(Option.CONDITIONS, p.getHealthConditions(), conditionBoxes)),
                Ui.card(Ui.heading("Shopping region"), Ui.muted("Used for search results and alternatives sold where you shop."), regionBox),
                new HBox(12, save, status));
    }

    private FlowPane checkGrid(List<Option> options, List<String> selected, Map<String, CheckBox> boxes) {
        boxes.clear();
        FlowPane flow = new FlowPane(18, 10);
        for (Option o : options) {
            CheckBox cb = new CheckBox(o.label());
            cb.setSelected(selected.contains(o.id()));
            cb.setPrefWidth(300);
            boxes.put(o.id(), cb);
            flow.getChildren().add(cb);
        }
        return flow;
    }

    private static List<String> checked(Map<String, CheckBox> boxes) {
        List<String> out = new ArrayList<>();
        boxes.forEach((id, cb) -> { if (cb.isSelected()) out.add(id); });
        return out;
    }

    private void save(Button save) {
        UserProfile p = new UserProfile();
        List<String> allergies = checked(allergyBoxes);
        for (String s : otherAllergies.getText().split(",")) {
            String a = s.trim().toLowerCase();
            if (!a.isEmpty() && !allergies.contains(a)) allergies.add(a);
        }
        p.setAllergies(allergies);
        p.setDietaryPreferences(checked(dietBoxes));
        p.setGoals(checked(goalBoxes));
        p.setHealthConditions(checked(conditionBoxes));
        p.setRegion(regionBox.getValue().code());

        save.setDisable(true);
        status.setText("Saving…");
        Ui.runAsync(() -> ApiClient.get().updateProfile(p), user -> {
            save.setDisable(false);
            Session.get().setRegion(p.getRegion());
            Session.get().setUser(user); // also rebuilds this view
            status.setText("Saved. Products are now checked against your profile.");
        }, err -> {
            save.setDisable(false);
            status.setText(Ui.message(err));
        });
    }
}
