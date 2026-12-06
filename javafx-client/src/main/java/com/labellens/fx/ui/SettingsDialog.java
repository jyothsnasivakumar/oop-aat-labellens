package com.labellens.fx.ui;

import com.labellens.fx.api.ApiClient;
import com.labellens.fx.api.Session;
import com.labellens.fx.json.JsonObject;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Choose which LabelLens server to use (local or deployed) and test the connection. */
public class SettingsDialog extends Dialog<Void> {

    public SettingsDialog(Window owner) {
        initOwner(owner);
        setTitle("Server settings");
        setHeaderText("Address of the LabelLens backend");
        getDialogPane().getStylesheets().addAll(owner.getScene().getStylesheets());
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Session session = Session.get();
        TextField url = new TextField(session.getServerUrl());
        HBox.setHgrow(url, Priority.ALWAYS);
        Label status = new Label();
        status.setWrapText(true);
        Button test = new Button("Test connection");
        test.setOnAction(e -> {
            String previous = session.getServerUrl();
            session.setServerUrl(url.getText());
            status.setText("Checking…");
            Ui.runAsync(() -> ApiClient.get().checkHealth(), (JsonObject res) -> {
                boolean db = res.getObject("database").getBoolean("connected", false);
                status.setText("Connected. Database: " + (db ? "MongoDB" : "in-memory (no MONGODB_URI)"));
                session.setServerUrl(previous);
            }, err -> {
                status.setText(Ui.message(err));
                session.setServerUrl(previous);
            });
        });

        VBox box = new VBox(10,
                new Label("Use http://localhost:3000 when you run `npm run dev`, or your deployed https address."),
                new HBox(8, url, test), status);
        box.setPrefWidth(480);
        getDialogPane().setContent(box);
        setResultConverter(button -> {
            if (button == ButtonType.OK) session.setServerUrl(url.getText());
            return null;
        });
    }
}
