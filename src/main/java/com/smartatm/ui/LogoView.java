package com.smartatm.ui;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

/**
 * The Smart ATM mark, drawn with plain shapes (no image file needed):
 * contactless arcs for "smart", and a brass bar for the cash slot.
 * Design units are on a 128 x 128 grid and scaled to the requested size.
 */
final class LogoView extends Group {

    private static final Color BRASS = Color.web("#C8A15A");
    private static final double[] RADII = {20, 34, 48};
    private static final double[] RESTING_OPACITY = {1.0, 0.78, 0.55};

    private final Arc[] arcs = new Arc[RADII.length];
    private final FadeTransition[] pulses = new FadeTransition[RADII.length];

    LogoView(double size) {
        double s = size / 128.0;

        Rectangle badge = new Rectangle(2 * s, 2 * s, 124 * s, 124 * s);
        badge.setArcWidth(56 * s);
        badge.setArcHeight(56 * s);
        badge.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#1B2B4B")), new Stop(1, Color.web("#0A1020"))));
        badge.setStroke(BRASS);
        badge.setStrokeWidth(Math.max(1.2, 2 * s));
        getChildren().add(badge);

        double cx = 44 * s;
        double cy = 62 * s;
        getChildren().add(new Circle(cx, cy, 8 * s, BRASS));

        for (int i = 0; i < arcs.length; i++) {
            Arc arc = new Arc(cx, cy, RADII[i] * s, RADII[i] * s, -42, 84);
            arc.setType(ArcType.OPEN);
            arc.setFill(Color.TRANSPARENT);
            arc.setStroke(BRASS);
            arc.setStrokeWidth(7 * s);
            arc.setStrokeLineCap(StrokeLineCap.ROUND);
            arc.setOpacity(RESTING_OPACITY[i]);
            arcs[i] = arc;
            getChildren().add(arc);
        }

        Rectangle slot = new Rectangle(34 * s, 100 * s, 60 * s, 7 * s);
        slot.setArcWidth(7 * s);
        slot.setArcHeight(7 * s);
        slot.setFill(BRASS);
        slot.setOpacity(0.9);
        getChildren().add(slot);
    }

    /** "SMART" in white and "ATM" in brass, side by side. */
    static HBox wordmark(double fontSize) {
        String size = "-fx-font-size: " + (int) fontSize + "px;";
        Label smart = Ui.label("SMART", "sa-word-a");
        Label atm = Ui.label("ATM", "sa-word-b");
        smart.setStyle(size);
        atm.setStyle(size);
        HBox box = new HBox(7, smart, atm);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** Makes the arcs pulse outward one after another, like a contactless signal. */
    void animate() {
        stop();
        for (int i = 0; i < arcs.length; i++) {
            FadeTransition pulse = new FadeTransition(Duration.millis(900), arcs[i]);
            pulse.setFromValue(0.2);
            pulse.setToValue(1.0);
            pulse.setAutoReverse(true);
            pulse.setCycleCount(Animation.INDEFINITE);
            pulse.setDelay(Duration.millis(i * 260L));
            pulses[i] = pulse;
            pulse.play();
        }
    }

    void stop() {
        for (int i = 0; i < pulses.length; i++) {
            if (pulses[i] != null) {
                pulses[i].stop();
                pulses[i] = null;
                arcs[i].setOpacity(RESTING_OPACITY[i]);
            }
        }
    }
}
