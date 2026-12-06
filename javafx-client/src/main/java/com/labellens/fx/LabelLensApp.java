package com.labellens.fx;

import com.labellens.fx.ui.MainWindow;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Entry point of the JavaFX client for the LabelLens backend. */
public class LabelLensApp extends Application {

    @Override
    public void start(Stage stage) {
        MainWindow window = new MainWindow(stage);
        Scene scene = new Scene(window.getRoot(), 1180, 760);
        scene.getStylesheets().add(getClass().getResource("styles.css").toExternalForm());
        stage.setTitle("LabelLens — know what's in your food");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
        window.start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
