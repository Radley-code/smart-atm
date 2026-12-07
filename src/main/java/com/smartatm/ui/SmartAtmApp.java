package com.smartatm.ui;

import atlantafx.base.theme.PrimerDark;
import com.smartatm.model.Account;
import com.smartatm.repository.CsvAccountRepository;
import com.smartatm.repository.DemoData;
import com.smartatm.service.BankService;
import com.smartatm.service.CashDispenser;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.effect.BoxBlur;
import javafx.scene.effect.Effect;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.nio.file.Path;
import java.util.Objects;

/** The JavaFX application: wires the bank to the screens and moves between them. */
public class SmartAtmApp extends Application {

    private BankService bank;
    private final StackPane screens = new StackPane();
    private final Toast toast = new Toast();

    @Override
    public void start(Stage stage) {
        // AtlantaFX supplies the base look of every control; smartatm.css then applies our palette.
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());

        bank = new BankService(CashDispenser.withDefaultStock(), new CsvAccountRepository(Path.of("data")));
        bank.loadAccounts(DemoData.seedAccounts());

        StackPane root = new StackPane(screens, toast);
        Scene scene = new Scene(root, 1180, 760);
        scene.getStylesheets().add(Ui.CSS);

        stage.setTitle("Smart ATM");
        stage.setMinWidth(360);
        stage.setMinHeight(560);
        stage.setScene(scene);
        try {
            stage.getIcons().add(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/logo.png"))));
        } catch (RuntimeException ignored) {
            // The window simply keeps the default icon.
        }

        showLogin();
        stage.show();
    }

    private void showLogin() {
        swap(new LoginView(bank, this::showDashboard));
    }

    private void showDashboard(Account account) {
        swap(new DashboardView(bank, account, toast, this::logout));
    }

    private void logout() {
        showLogin();
        toast.show("You have been signed out.", true);
    }

    /** Cross-fades to the next screen with beautiful animations, then removes the previous one. */
    private void swap(Node next) {
        Node previous = screens.getChildren().isEmpty() ? null : screens.getChildren().get(0);
        next.setOpacity(0);
        next.setScaleX(0.95);
        next.setScaleY(0.95);
        next.setTranslateY(24);
        screens.getChildren().add(next);

        // Entry animation: welcoming scale up + fade in + slide up
        FadeTransition enterFade = new FadeTransition(Duration.millis(480), next);
        enterFade.setFromValue(0);
        enterFade.setToValue(1);
        enterFade.setInterpolator(Interpolator.EASE_OUT);

        ScaleTransition enterScale = new ScaleTransition(Duration.millis(480), next);
        enterScale.setFromX(0.95);
        enterScale.setToX(1.0);
        enterScale.setFromY(0.95);
        enterScale.setToY(1.0);
        enterScale.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition enterSlide = new TranslateTransition(Duration.millis(480), next);
        enterSlide.setFromY(24);
        enterSlide.setToY(0);
        enterSlide.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition enter = new ParallelTransition(enterFade, enterScale, enterSlide);

        if (previous == null) {
            enter.play();
            return;
        }

        // Exit animation: dramatic scale down + fade out + slide away
        Effect blur = new BoxBlur(8, 8, 3);
        previous.setEffect(blur);

        FadeTransition exitFade = new FadeTransition(Duration.millis(320), previous);
        exitFade.setFromValue(1);
        exitFade.setToValue(0);
        exitFade.setInterpolator(Interpolator.EASE_IN);

        ScaleTransition exitScale = new ScaleTransition(Duration.millis(320), previous);
        exitScale.setFromX(1.0);
        exitScale.setToX(1.05);
        exitScale.setFromY(1.0);
        exitScale.setToY(1.05);
        exitScale.setInterpolator(Interpolator.EASE_IN);

        TranslateTransition exitSlide = new TranslateTransition(Duration.millis(320), previous);
        exitSlide.setFromY(0);
        exitSlide.setToY(-16);
        exitSlide.setInterpolator(Interpolator.EASE_IN);

        ParallelTransition exit = new ParallelTransition(exitFade, exitScale, exitSlide);
        exit.setOnFinished(e -> {
            screens.getChildren().remove(previous);
            previous.setOpacity(1);
            previous.setScaleX(1.0);
            previous.setScaleY(1.0);
            previous.setTranslateY(0);
            previous.setEffect(null);
        });

        // Play exit first, then enter for a dramatic sequence
        SequentialTransition sequence = new SequentialTransition(exit, enter);
        sequence.play();
    }
}
