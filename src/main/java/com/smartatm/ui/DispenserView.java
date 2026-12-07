package com.smartatm.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The cash slot: banknotes glide out one after another when a withdrawal succeeds. */
final class DispenserView extends VBox {

    private static final double WIDTH = 380;
    private static final double HEIGHT = 112;
    private static final double NOTE_W = 118;
    private static final double NOTE_H = 56;
    private static final int MAX_VISIBLE = 8;

    private final Pane notesPane = new Pane();
    private final Label caption = Ui.label("Ready", "sa-muted");
    private final Rectangle slot = new Rectangle(WIDTH, 14);
    private double scale = 1;

    DispenserView() {
        super(10);
        setAlignment(Pos.TOP_CENTER);
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);

        slot.setArcWidth(14);
        slot.setArcHeight(14);
        slot.setFill(Color.web("#05080F"));
        slot.setStroke(Color.web("#C8A15A"));
        slot.setStrokeWidth(1.5);

        notesPane.setMinSize(WIDTH, HEIGHT);
        notesPane.setPrefSize(WIDTH, HEIGHT);
        notesPane.setMaxSize(WIDTH, HEIGHT);
        notesPane.setClip(new Rectangle(WIDTH, HEIGHT));
        widthProperty().addListener((obs, oldWidth, newWidth) -> resizeDispenser(newWidth.doubleValue()));

        getChildren().addAll(slot, notesPane, caption);
    }

    private void resizeDispenser(double availableWidth) {
        if (availableWidth <= 0) {
            return;
        }
        double width = Math.min(WIDTH, Math.max(220, availableWidth));
        scale = width / WIDTH;
        double height = HEIGHT * scale;
        slot.setWidth(width);
        slot.setArcWidth(14 * scale);
        slot.setArcHeight(14 * scale);
        notesPane.setMinSize(width, height);
        notesPane.setPrefSize(width, height);
        notesPane.setMaxSize(width, height);
        notesPane.setClip(new Rectangle(width, height));
    }

    void reset() {
        notesPane.getChildren().clear();
        caption.setText("Ready");
    }

    /** notes: banknote value -> how many of that note. */
    void play(Map<Integer, Integer> notes) {
        notesPane.getChildren().clear();

        List<Integer> values = new ArrayList<>();
        notes.forEach((value, count) -> {
            for (int i = 0; i < count; i++) {
                values.add(value);
            }
        });

        int shown = Math.min(values.size(), MAX_VISIBLE);
        double noteWidth = NOTE_W * scale;
        double noteHeight = NOTE_H * scale;
        ParallelTransition all = new ParallelTransition();
        for (int i = 0; i < shown; i++) {
            StackPane note = banknote(values.get(i), scale);
            double x = shown == 1 ? (WIDTH * scale - noteWidth) / 2
                    : 14 * scale + i * (WIDTH * scale - 28 * scale - noteWidth) / (shown - 1);
            double y = 14 * scale + (i % 2) * 16 * scale;
            note.setLayoutX(x);
            note.setLayoutY(y);
            note.setRotate(i % 2 == 0 ? -3 : 3);
            note.setTranslateY(-(y + noteHeight + 12 * scale));
            note.setOpacity(0);
            notesPane.getChildren().add(note);

            TranslateTransition glide = new TranslateTransition(Duration.millis(460), note);
            glide.setToY(0);
            glide.setInterpolator(Interpolator.EASE_OUT);
            FadeTransition appear = new FadeTransition(Duration.millis(160), note);
            appear.setToValue(1);
            ParallelTransition one = new ParallelTransition(glide, appear);
            one.setDelay(Duration.millis(i * 150L));
            all.getChildren().add(one);
        }
        all.play();

        int extra = values.size() - shown;
        caption.setText(values.size() + (values.size() == 1 ? " note dispensed" : " notes dispensed")
                + (extra > 0 ? "  (" + extra + " more not shown)" : ""));
    }

    private static StackPane banknote(int value, double scale) {
        double width = NOTE_W * scale;
        double height = NOTE_H * scale;
        Rectangle body = new Rectangle(width, height);
        body.setArcWidth(10);
        body.setArcHeight(10);
        body.setFill(colourFor(value));

        Rectangle frame = new Rectangle(width - 12 * scale, height - 12 * scale);
        frame.setArcWidth(6);
        frame.setArcHeight(6);
        frame.setFill(Color.TRANSPARENT);
        frame.setStroke(Color.rgb(255, 255, 255, 0.35));

        Label amount = new Label(Ui.money(value));
        amount.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: "
                + Math.max(10, 16 * scale) + "px;");
        Label unit = new Label("FCFA");
        unit.setStyle("-fx-text-fill: rgba(255,255,255,0.75); -fx-font-size: "
                + Math.max(8, 10 * scale) + "px;");
        VBox text = new VBox(0, amount, unit);
        text.setAlignment(Pos.CENTER);

        StackPane note = new StackPane(body, frame, text);
        note.setMinSize(width, height);
        note.setPrefSize(width, height);
        note.setMaxSize(width, height);
        note.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.45)));
        return note;
    }

    private static Color colourFor(int value) {
        return switch (value) {
            case 10_000 -> Color.web("#3F7D6E");
            case 5_000 -> Color.web("#B8693D");
            case 2_000 -> Color.web("#7C5A86");
            case 1_000 -> Color.web("#4A6C9B");
            default -> Color.web("#58637A");
        };
    }
}
