package com.smartatm.ui;

import atlantafx.base.theme.PrimerDark;
import com.smartatm.model.Account;
import com.smartatm.repository.CsvAccountRepository;
import com.smartatm.repository.DemoData;
import com.smartatm.service.BankService;
import com.smartatm.service.CashDispenser;
import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.Scene;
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
        stage.setMinWidth(1040);
        stage.setMinHeight(700);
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

    /** Cross-fades to the next screen, then removes the previous one. */
    private void swap(Node next) {
        Node previous = screens.getChildren().isEmpty() ? null : screens.getChildren().get(0);
        next.setOpacity(0);
        screens.getChildren().add(next);
        FadeTransition fade = new FadeTransition(Duration.millis(380), next);
        fade.setToValue(1);
        fade.setOnFinished(e -> screens.getChildren().remove(previous));
        fade.play();
    }
}
