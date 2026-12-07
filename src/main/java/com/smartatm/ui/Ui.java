package com.smartatm.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Small shared helpers: formatting, widget factories and reusable animations. */
final class Ui {

    static final String CSS = Ui.class.getResource("/smartatm.css").toExternalForm();
    static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private Ui() { }

    // ---------- Formatting ----------

    /** 250000 becomes "250 000". */
    static String money(long amount) {
        return String.format(Locale.ROOT, "%,d", amount).replace(',', ' ');
    }

    /** Reads a whole amount typed by the customer; returns -1 when empty or invalid. */
    static long parseAmount(String text) {
        String digits = text == null ? "" : text.replace(" ", "").trim();
        if (!digits.matches("\\d{1,9}")) {
            return -1;
        }
        return Long.parseLong(digits);
    }

    // ---------- Widget factories ----------

    static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    static Button button(String text, String... styleClasses) {
        Button button = new Button(text);
        button.getStyleClass().addAll(styleClasses);
        return button;
    }

    static VBox card(double spacing, Node... children) {
        VBox box = new VBox(spacing, children);
        box.getStyleClass().add("sa-card");
        box.setPadding(new Insets(22));
        return box;
    }

    /** Switches a row of cards to a vertical stack when there is not enough width. */
    static StackPane responsiveRow(double breakpoint, Node... children) {
        HBox row = new HBox(18);
        VBox column = new VBox(18);
        StackPane wrapper = new StackPane();
        wrapper.setMaxWidth(Double.MAX_VALUE);
        row.setMaxWidth(Double.MAX_VALUE);
        column.setMaxWidth(Double.MAX_VALUE);

        for (Node child : children) {
            if (child instanceof Region region) {
                region.setMinWidth(0);
                region.setMaxWidth(Double.MAX_VALUE);
            }
            HBox.setHgrow(child, Priority.ALWAYS);
        }

        Runnable updateLayout = () -> {
            boolean narrow = wrapper.getWidth() < breakpoint;
            Node activeLayout = wrapper.getChildren().isEmpty() ? null : wrapper.getChildren().get(0);
            if ((narrow && activeLayout == column) || (!narrow && activeLayout == row)) {
                return;
            }
            row.getChildren().clear();
            column.getChildren().clear();
            if (narrow) {
                column.getChildren().setAll(children);
                wrapper.getChildren().setAll(column);
            } else {
                row.getChildren().setAll(children);
                wrapper.getChildren().setAll(row);
            }
        };
        wrapper.widthProperty().addListener((obs, oldWidth, newWidth) -> updateLayout.run());
        updateLayout.run();
        return wrapper;
    }

    /** A row of quick-amount buttons that fill the given text field. */
    static FlowPane chips(long[] amounts, TextField target) {
        FlowPane flow = new FlowPane(8, 8);
        for (long amount : amounts) {
            Button chip = button(money(amount), "sa-chip");
            chip.setFocusTraversable(false);
            chip.setOnAction(e -> target.setText(String.valueOf(amount)));
            flow.getChildren().add(chip);
        }
        return flow;
    }

    /** Only digits, and at most maxLength of them. */
    static void restrictToDigits(TextField field, int maxLength) {
        field.setTextFormatter(new TextFormatter<>(change -> {
            String text = change.getControlNewText();
            return text.matches("\\d*") && text.length() <= maxLength ? change : null;
        }));
    }

    /** Stops a region's children from painting outside its own bounds. */
    static void clipToBounds(Region region) {
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(region.widthProperty());
        clip.heightProperty().bind(region.heightProperty());
        region.setClip(clip);
    }

    // ---------- Animations ----------

    /** Fades a node in while it glides up from fromY pixels below its final position. */
    static void slideFadeIn(Node node, double fromY, int millis, int delayMillis) {
        node.setOpacity(0);
        node.setTranslateY(fromY);
        FadeTransition fade = new FadeTransition(Duration.millis(millis), node);
        fade.setToValue(1);
        TranslateTransition glide = new TranslateTransition(Duration.millis(millis), node);
        glide.setToY(0);
        glide.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition both = new ParallelTransition(fade, glide);
        both.setDelay(Duration.millis(delayMillis));
        both.play();
    }

    /** A dramatic shake with scale pulse, used to signal a rejected action. */
    static void shake(Node node) {
        // Quick left-right shake
        TranslateTransition shakeX = new TranslateTransition(Duration.millis(50), node);
        shakeX.setFromX(-12);
        shakeX.setToX(12);
        shakeX.setCycleCount(5);
        shakeX.setAutoReverse(true);
        shakeX.setInterpolator(Interpolator.EASE_BOTH);

        // Scale pulse for emphasis
        ScaleTransition pulse = new ScaleTransition(Duration.millis(100), node);
        pulse.setFromX(1.0);
        pulse.setToX(1.03);
        pulse.setFromY(1.0);
        pulse.setToY(1.03);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(2);
        pulse.setInterpolator(Interpolator.EASE_BOTH);

        ParallelTransition both = new ParallelTransition(shakeX, pulse);
        both.setOnFinished(e -> {
            node.setTranslateX(0);
            node.setScaleX(1.0);
            node.setScaleY(1.0);
        });
        both.play();
    }

    /** Counts a number up from zero, e.g. the balance, ending with the given suffix. */
    static void countUp(Label label, long target, String suffix) {
        LongProperty value = new SimpleLongProperty(0);
        value.addListener((obs, old, now) -> label.setText(money(now.longValue()) + suffix));
        label.setText(money(0) + suffix);
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(value, 0L)),
                new KeyFrame(Duration.millis(850), new KeyValue(value, target, Interpolator.EASE_OUT)));
        timeline.play();
    }

    /** Smoothly fills a progress bar from empty to the target (0.0 - 1.0). */
    static void fillProgress(ProgressBar bar, double target) {
        bar.setProgress(0);
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.millis(750),
                        new KeyValue(bar.progressProperty(), target, Interpolator.EASE_OUT)));
        timeline.play();
    }
}
