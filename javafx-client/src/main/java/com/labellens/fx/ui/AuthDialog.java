package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.api.Session;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Sign in or create an account. The dialog's result is true once the user is signed in. */
public class AuthDialog extends Dialog<Boolean> {

    private final Label error = new Label();

    public AuthDialog(Window owner) {
        initOwner(owner);
        setTitle("Sign in to LabelLens");
        setHeaderText("Sign in to get allergy alerts and personal warnings, and to save favourites.");
        getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        getDialogPane().getStylesheets().addAll(owner.getScene().getStylesheets());
        error.getStyleClass().add("error-text");
        error.setWrapText(true);

        TabPane tabs = new TabPane(new Tab("Sign in", loginForm()), new Tab("Create account", registerForm()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> error.setText(""));

        VBox box = new VBox(10, tabs, error);
        box.setPrefWidth(420);
        getDialogPane().setContent(box);
        setResultConverter(button -> Session.get().isLoggedIn());
    }

    private GridPane loginForm() {
        TextField email = new TextField();
        PasswordField password = new PasswordField();
        Button submit = new Button("Sign in");
        submit.getStyleClass().add("primary-button");
        submit.setDefaultButton(true);
        submit.setOnAction(e -> {
            if (email.getText().isBlank() || password.getText().isEmpty()) {
                error.setText("Enter your email and password.");
                return;
            }
            submit.setDisable(true);
            Ui.runAsync(() -> ApiClient.get().login(email.getText().trim(), password.getText()),
                    res -> finish(res.token(), res),
                    err -> { submit.setDisable(false); error.setText(Ui.message(err)); });
        });
        GridPane grid = form();
        grid.addRow(0, new Label("Email"), email);
        grid.addRow(1, new Label("Password"), password);
        grid.add(submit, 1, 2);
        return grid;
    }

    private GridPane registerForm() {
        TextField name = new TextField();
        TextField email = new TextField();
        PasswordField password = new PasswordField();
        CheckBox dietitian = new CheckBox("I am a registered dietitian");
        TextField credentials = new TextField();
        credentials.setPromptText("Registration / licence number");
        credentials.disableProperty().bind(dietitian.selectedProperty().not());
        Button submit = new Button("Create account");
        submit.getStyleClass().add("primary-button");
        submit.setOnAction(e -> {
            if (name.getText().isBlank() || email.getText().isBlank()) {
                error.setText("Name and email are required.");
                return;
            }
            if (password.getText().length() < 6) {
                error.setText("Password must be at least 6 characters.");
                return;
            }
            if (dietitian.isSelected() && credentials.getText().isBlank()) {
                error.setText("Dietitians must provide a registration / licence number.");
                return;
            }
            submit.setDisable(true);
            Ui.runAsync(() -> ApiClient.get().register(name.getText().trim(), email.getText().trim(),
                            password.getText(), dietitian.isSelected(), credentials.getText().trim()),
                    res -> finish(res.token(), res),
                    err -> { submit.setDisable(false); error.setText(Ui.message(err)); });
        });
        GridPane grid = form();
        grid.addRow(0, new Label("Name"), name);
        grid.addRow(1, new Label("Email"), email);
        grid.addRow(2, new Label("Password"), password);
        grid.add(dietitian, 1, 3);
        grid.addRow(4, new Label("Licence no."), credentials);
        grid.add(submit, 1, 5);
        return grid;
    }

    private void finish(String token, ApiClient.AuthResult res) {
        Session.get().signIn(token, res.user());
        setResult(true);
        close();
    }

    private static GridPane form() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16, 4, 4, 4));
        return grid;
    }
}
