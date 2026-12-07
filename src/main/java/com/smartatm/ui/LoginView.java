package com.smartatm.ui;

import com.smartatm.exception.AccountLockedException;
import com.smartatm.exception.AccountNotFoundException;
import com.smartatm.exception.InvalidPinException;
import com.smartatm.model.Account;
import com.smartatm.service.BankService;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Split-screen sign-in: brand on the left, card number + PIN keypad on the right. */
final class LoginView extends StackPane {

    private final BankService bank;
    private final Consumer<Account> onSuccess;

    private final TextField cardField = new TextField();
    private final PasswordField pinField = new PasswordField();
    private final Label status = Ui.label("", "sa-error");
    private final LogoView heroLogo = new LogoView(112);
    private final List<Animation> loops = new ArrayList<>();
    private VBox loginCard;
    private StackPane brand;
    private StackPane form;
    private HBox split;

    LoginView(BankService bank, Consumer<Account> onSuccess) {
        this.bank = bank;
        this.onSuccess = onSuccess;
        getStyleClass().add("sa-app-bg");

        brand = brandPane();
        form = formPane();
        split = new HBox(brand, form);
        getChildren().add(split);
        split.widthProperty().addListener((obs, oldWidth, newWidth) ->
                updateResponsiveLayout(newWidth.doubleValue()));
        updateResponsiveLayout(getWidth());

        // Run the endless animations only while this screen is actually on display.
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                heroLogo.stop();
                loops.forEach(Animation::pause);
            } else {
                heroLogo.animate();
                loops.forEach(Animation::play);
                Platform.runLater(cardField::requestFocus);
            }
        });
        // Dramatic entrance: slide up with fade and scale
        loginCard.setOpacity(0);
        loginCard.setTranslateY(40);
        loginCard.setScaleX(0.92);
        loginCard.setScaleY(0.92);

        FadeTransition cardFade = new FadeTransition(Duration.millis(580), loginCard);
        cardFade.setFromValue(0);
        cardFade.setToValue(1);
        cardFade.setInterpolator(Interpolator.EASE_OUT);

        ScaleTransition cardScale = new ScaleTransition(Duration.millis(580), loginCard);
        cardScale.setFromX(0.92);
        cardScale.setToX(1.0);
        cardScale.setFromY(0.92);
        cardScale.setToY(1.0);
        cardScale.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition cardSlide = new TranslateTransition(Duration.millis(580), loginCard);
        cardSlide.setFromY(40);
        cardSlide.setToY(0);
        cardSlide.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition cardEnter = new ParallelTransition(cardFade, cardScale, cardSlide);
        cardEnter.setDelay(Duration.millis(120));
        cardEnter.play();
    }

    // ---------- Left side: brand ----------

    private StackPane brandPane() {
        StackPane pane = new StackPane();
        pane.getStyleClass().add("sa-brand");
        HBox.setHgrow(pane, Priority.ALWAYS);
        Ui.clipToBounds(pane);

        for (int i = 0; i < 4; i++) {
            Circle ring = new Circle(150 + i * 85);
            ring.setFill(Color.TRANSPARENT);
            ring.setStroke(Color.web("#C8A15A", 0.10 - i * 0.02));
            ring.setStrokeWidth(1.5);
            ScaleTransition breathe = new ScaleTransition(Duration.seconds(4 + i * 1.2), ring);
            breathe.setFromX(0.95);
            breathe.setToX(1.05);
            breathe.setFromY(0.95);
            breathe.setToY(1.05);
            breathe.setAutoReverse(true);
            breathe.setCycleCount(Animation.INDEFINITE);
            breathe.setInterpolator(Interpolator.SPLINE(0.4, 0.0, 0.2, 1.0));
            loops.add(breathe);
            pane.getChildren().add(ring);
        }

        HBox wordmark = LogoView.wordmark(40);
        wordmark.setAlignment(Pos.CENTER);
        Label tagline = Ui.label("Secure self-service banking", "sa-tagline");
        VBox points = new VBox(11,
                point("PIN-protected cards, locked after three wrong attempts"),
                point("Deposits, withdrawals and transfers in seconds"),
                point("Every transaction recorded, timestamped and saved"));
        VBox.setMargin(points, new Insets(20, 0, 0, 0));

        VBox content = new VBox(16, heroLogo, wordmark, tagline, points);
        content.setAlignment(Pos.CENTER);
        content.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        Label footer = Ui.label("FINISTECH  ·  Java Programming Project", "sa-muted-small");
        StackPane.setAlignment(footer, Pos.BOTTOM_LEFT);
        StackPane.setMargin(footer, new Insets(0, 0, 26, 36));

        pane.getChildren().addAll(content, footer);
        return pane;
    }

    private static HBox point(String text) {
        Circle dot = new Circle(3.5, Color.web("#C8A15A"));
        HBox row = new HBox(11, dot, Ui.label(text, "sa-point"));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // ---------- Right side: sign-in form ----------

    private StackPane formPane() {
        StackPane pane = new StackPane();
        pane.setPrefWidth(500);
        pane.setMinWidth(0);
        pane.setMaxWidth(520);
        pane.setPadding(new Insets(24));

        cardField.setPromptText("Card number (16 digits)");
        cardField.getStyleClass().add("sa-field");
        Ui.restrictToDigits(cardField, 16);
        cardField.setOnAction(e -> pinField.requestFocus());
        cardField.textProperty().addListener((obs, old, now) -> status.setText(""));

        pinField.setPromptText("PIN (4 digits)");
        pinField.getStyleClass().add("sa-field");
        Ui.restrictToDigits(pinField, 4);
        pinField.setOnAction(e -> attemptLogin());
        pinField.textProperty().addListener((obs, old, now) -> status.setText(""));

        status.setWrapText(true);

        Button signIn = Ui.button("Sign in", "sa-primary");
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setOnAction(e -> attemptLogin());

        loginCard = Ui.card(12,
                Ui.label("SIGN IN", "sa-eyebrow"),
                Ui.label("Welcome back", "sa-title"),
                Ui.label("Enter your card number, then your PIN.", "sa-muted"),
                cardField, pinField, keypad(), status, signIn);
        loginCard.getStyleClass().add("sa-login-card");
        loginCard.setPadding(new Insets(28, 30, 26, 30));
        loginCard.setMinWidth(0);
        loginCard.setMaxSize(400, Region.USE_PREF_SIZE);

        StackPane cardFrame = new StackPane(loginCard);
        cardFrame.setPadding(new Insets(18, 2, 22, 2));
        StackPane.setAlignment(loginCard, Pos.CENTER);

        ScrollPane loginScroll = new ScrollPane(cardFrame);
        loginScroll.setFitToWidth(true);
        loginScroll.setFitToHeight(true);
        loginScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        loginScroll.setMinSize(0, 0);
        loginScroll.setMaxSize(400, Double.MAX_VALUE);
        loginScroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        pane.getChildren().add(loginScroll);
        return pane;
    }

    private void updateResponsiveLayout(double width) {
        boolean compact = width < 900;
        brand.setVisible(!compact);
        brand.setManaged(!compact);
        HBox.setHgrow(form, compact ? Priority.ALWAYS : Priority.NEVER);
        form.setPrefWidth(compact ? width : 500);
        form.setMaxWidth(compact ? Double.MAX_VALUE : 520);
        form.setPadding(width < 480 ? new Insets(12) : new Insets(24));
        if (loginCard != null) {
            loginCard.setPadding(width < 480
                    ? new Insets(20, 18, 18, 18)
                    : new Insets(28, 30, 26, 30));
        }
    }

    private GridPane keypad() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        for (int c = 0; c < 3; c++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 3);
            grid.getColumnConstraints().add(column);
        }
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "Clear", "0", "Del"};
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            Button button = Ui.button(key, "sa-key");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setFocusTraversable(false);
            button.setOnAction(e -> press(key));
            grid.add(button, i % 3, i / 3);
        }
        return grid;
    }

    private void press(String key) {
        String pin = pinField.getText();
        switch (key) {
            case "Clear" -> pinField.clear();
            case "Del" -> {
                if (!pin.isEmpty()) {
                    pinField.setText(pin.substring(0, pin.length() - 1));
                }
            }
            default -> {
                if (pin.length() < 4) {
                    pinField.setText(pin + key);
                }
            }
        }
    }

    // ---------- Sign-in logic ----------

    private void fail(String message) {
        status.setText(message);
        Ui.shake(loginCard);
    }

    private void attemptLogin() {
        String card = cardField.getText().trim();
        String pin = pinField.getText();
        if (card.length() != 16) {
            fail("Enter your 16-digit card number.");
            return;
        }
        if (pin.length() != 4) {
            fail("Enter your 4-digit PIN.");
            return;
        }
        try {
            Account account = bank.login(card, pin);
            pinField.clear();
            onSuccess.accept(account);
        } catch (AccountNotFoundException e) {
            pinField.clear();
            fail("Card not recognised.");
        } catch (InvalidPinException | AccountLockedException e) {
            pinField.clear();
            fail(e.getMessage());
        }
    }
}
