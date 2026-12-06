package com.labellens.fx.ui;

import com.labellens.fx.api.ApiException;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shared helpers: background work and small reusable UI pieces. */
public final class Ui {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "labellens-api");
        t.setDaemon(true);
        return t;
    });

    private Ui() { }

    /** Work that may throw (an API call). */
    @FunctionalInterface
    public interface Work<T> {
        T call() throws Exception;
    }

    @FunctionalInterface
    public interface Handler<T> {
        void handle(T value);
    }

    /** Runs work on a background thread, then the success or error handler on the JavaFX thread. */
    public static <T> void runAsync(Work<T> work, Handler<T> onSuccess, Handler<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.handle(task.getValue()));
        task.setOnFailed(e -> onError.handle(task.getException()));
        POOL.submit(task);
    }

    /** Same as above, showing errors in a dialog. */
    public static <T> void runAsync(Work<T> work, Handler<T> onSuccess) {
        runAsync(work, onSuccess, Ui::showError);
    }

    public static String message(Throwable t) {
        if (t instanceof ApiException) return t.getMessage();
        return t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
    }

    public static void showError(Throwable t) {
        showError(message(t));
    }

    public static void showError(String message) {
        Runnable show = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR, message);
            alert.setHeaderText(null);
            alert.setTitle("LabelLens");
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) show.run(); else Platform.runLater(show);
    }

    public static void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setHeaderText(null);
        alert.setTitle("LabelLens");
        alert.showAndWait();
    }

    // --------------------------------------------------------------- widgets

    public static Label label(String text, String... styleClasses) {
        Label l = new Label(text);
        l.getStyleClass().addAll(styleClasses);
        l.setWrapText(true);
        return l;
    }

    public static Label heading(String text) {
        return label(text, "section-title");
    }

    public static Label muted(String text) {
        return label(text, "muted");
    }

    /** A rounded tag, e.g. an allergen or a risk level. */
    public static Label chip(String text, String tone) {
        Label l = new Label(text);
        l.getStyleClass().addAll("chip", "chip-" + tone);
        return l;
    }

    public static FlowPane chips(List<String> texts, String tone) {
        FlowPane flow = new FlowPane(6, 6);
        for (String t : texts) flow.getChildren().add(chip(t, tone));
        return flow;
    }

    /** A white rounded panel. */
    public static VBox card(Node... children) {
        VBox box = new VBox(8, children);
        box.getStyleClass().add("card");
        return box;
    }

    /** Bullet list of strings. */
    public static VBox bullets(List<String> items) {
        VBox box = new VBox(4);
        for (String s : items) box.getChildren().add(label("•  " + s));
        return box;
    }

    /** Colour class for a 0–100 health score: A ≥ 80, B ≥ 65, C ≥ 45, D ≥ 30, otherwise E. */
    public static String gradeOf(double score) {
        if (score >= 80) return "A";
        if (score >= 65) return "B";
        if (score >= 45) return "C";
        if (score >= 30) return "D";
        return "E";
    }

    /** A coloured circle with the health score in it. */
    public static StackPane scoreBadge(Double score, double size) {
        String grade = score == null ? "none" : gradeOf(score);
        Circle circle = new Circle(size / 2);
        circle.getStyleClass().addAll("score-circle", "grade-" + grade);
        Label value = new Label(score == null ? "–" : String.valueOf(Math.round(score)));
        value.getStyleClass().add("score-value");
        value.setStyle("-fx-font-size: " + Math.round(size * 0.38) + "px;");
        StackPane badge = new StackPane(circle, value);
        badge.setMinSize(size, size);
        badge.setMaxSize(size, size);
        badge.setAlignment(Pos.CENTER);
        return badge;
    }

    /** Product photo from a URL or a data: URL, loaded in the background; a placeholder if there is none. */
    public static Node productImage(String url, double size) {
        StackPane frame = new StackPane();
        frame.getStyleClass().add("image-frame");
        frame.setMinSize(size, size);
        frame.setPrefSize(size, size);
        frame.setMaxSize(size, size);
        Image image = loadImage(url, size);
        if (image == null) {
            Label placeholder = new Label("No photo");
            placeholder.getStyleClass().add("muted");
            frame.getChildren().add(placeholder);
        } else {
            ImageView view = new ImageView(image);
            view.setPreserveRatio(true);
            view.setFitWidth(size - 8);
            view.setFitHeight(size - 8);
            frame.getChildren().add(view);
        }
        return frame;
    }

    private static Image loadImage(String url, double size) {
        if (url == null || url.isBlank()) return null;
        try {
            if (url.startsWith("data:")) {
                int comma = url.indexOf(',');
                byte[] bytes = Base64.getDecoder().decode(url.substring(comma + 1));
                return new Image(new ByteArrayInputStream(bytes), size * 2, size * 2, true, true);
            }
            return new Image(url, size * 2, size * 2, true, true, true);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** "12.5" or "–" for a missing number. */
    public static String num(Double v) {
        if (v == null) return "–";
        double r = Math.round(v * 10) / 10.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.valueOf(r);
    }

    public static String capitalize(String s) {
        return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Turns "en:peanuts" into "Peanuts". */
    public static String tag(String s) {
        int colon = s.indexOf(':');
        return capitalize((colon >= 0 ? s.substring(colon + 1) : s).replace('-', ' '));
    }
}
