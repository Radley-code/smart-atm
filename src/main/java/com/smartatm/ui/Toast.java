package com.smartatm.ui;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** A short message that floats up at the bottom of the window, then fades away. */
final class Toast extends Label {

    private SequentialTransition running;

    Toast() {
        getStyleClass().add("sa-toast");
        setMouseTransparent(true);
        setOpacity(0);
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(this, Pos.BOTTOM_CENTER);
        StackPane.setMargin(this, new Insets(0, 0, 36, 0));
    }

    void show(String message, boolean success) {
        if (running != null) {
            running.stop();
        }
        getStyleClass().removeAll("sa-ok", "sa-bad");
        getStyleClass().add(success ? "sa-ok" : "sa-bad");
        setText(message);
        setTranslateY(14);

        FadeTransition in = new FadeTransition(Duration.millis(220), this);
        in.setFromValue(0);
        in.setToValue(1);
        TranslateTransition up = new TranslateTransition(Duration.millis(220), this);
        up.setToY(0);
        PauseTransition hold = new PauseTransition(Duration.millis(3400));
        FadeTransition out = new FadeTransition(Duration.millis(450), this);
        out.setToValue(0);

        running = new SequentialTransition(new ParallelTransition(in, up), hold, out);
        running.play();
    }
}
