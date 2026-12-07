package com.smartatm.ui;

import com.smartatm.model.Account;
import com.smartatm.service.BankService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;

/** The main screen after sign-in: header, side menu and a swappable content area. */
final class DashboardView extends BorderPane {

    private final Map<String, Panel> panels = new LinkedHashMap<>();
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final StackPane content = new StackPane();

    DashboardView(BankService bank, Account account, Toast toast, Runnable onLogout) {
        Session session = new Session(bank, account, toast, onLogout);
        getStyleClass().add("sa-app-bg");

        panels.put("Overview", new OverviewPanel(session));
        panels.put("Withdraw", new WithdrawPanel(session));
        panels.put("Deposit", new DepositPanel(session));
        panels.put("Transfer", new TransferPanel(session));
        panels.put("Statement", new StatementPanel(session));
        panels.put("Change PIN", new PinPanel(session));

        setTop(header(account, onLogout));
        setLeft(sidebar());
        content.setPadding(new Insets(28, 32, 28, 32));
        setCenter(content);

        show("Overview");
    }

    private HBox header(Account account, Runnable onLogout) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label name = Ui.label(account.getOwnerName(), "sa-row-title");
        name.setStyle("-fx-font-weight: bold;");
        Label card = Ui.label(Account.maskCardNumber(account.getCardNumber()), "sa-muted-small");
        VBox who = new VBox(2, name, card);
        who.setAlignment(Pos.CENTER_RIGHT);

        Label badge = Ui.label(account.getAccountType().toUpperCase(), "sa-badge");

        Button logout = Ui.button("Sign out", "sa-ghost");
        logout.setOnAction(e -> onLogout.run());

        HBox bar = new HBox(14, new LogoView(38), LogoView.wordmark(18), spacer, who, badge, logout);
        bar.getStyleClass().add("sa-header");
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    private VBox sidebar() {
        VBox box = new VBox(6);
        box.getStyleClass().add("sa-sidebar");
        box.setPrefWidth(230);
        box.setMinWidth(230);
        box.setPadding(new Insets(24, 16, 22, 16));

        Label menu = Ui.label("MENU", "sa-eyebrow");
        VBox.setMargin(menu, new Insets(0, 0, 8, 6));
        box.getChildren().add(menu);

        for (String name : panels.keySet()) {
            Button button = Ui.button(name, "sa-nav");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setAlignment(Pos.CENTER_LEFT);
            button.setOnAction(e -> show(name));
            navButtons.put(name, button);
            box.getChildren().add(button);
        }

        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        Label foot = Ui.label("Secure session\nChanges are saved automatically", "sa-muted-small");
        box.getChildren().addAll(grow, foot);
        return box;
    }

    private void show(String name) {
        navButtons.forEach((key, button) -> {
            button.getStyleClass().remove("sa-active");
            if (key.equals(name)) {
                button.getStyleClass().add("sa-active");
            }
        });
        Panel panel = panels.get(name);
        content.getChildren().setAll(panel);
        panel.onShow();
        Ui.slideFadeIn(panel, 12, 260, 0);
    }
}
