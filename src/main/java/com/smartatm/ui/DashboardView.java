package com.smartatm.ui;

import com.smartatm.model.Account;
import com.smartatm.service.BankService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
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
    private final ScrollPane contentScroll = new ScrollPane(content);
    private final FlowPane compactNav = new FlowPane(6, 6);
    private final VBox compactHeader = new VBox(8);
    private final HBox header;
    private final VBox sidebar;
    private VBox identity;
    private Label badge;
    private boolean compact;

    DashboardView(BankService bank, Account account, Toast toast, Runnable onLogout) {
        Session session = new Session(bank, account, toast, onLogout);
        getStyleClass().add("sa-app-bg");

        panels.put("Overview", new OverviewPanel(session));
        panels.put("Withdraw", new WithdrawPanel(session));
        panels.put("Deposit", new DepositPanel(session));
        panels.put("Transfer", new TransferPanel(session));
        panels.put("Statement", new StatementPanel(session));
        panels.put("Change PIN", new PinPanel(session));

        header = header(account, onLogout);
        sidebar = sidebar();
        compactNav.setMaxWidth(Double.MAX_VALUE);
        compactNav.setPadding(new Insets(0, 12, 10, 12));
        compactHeader.getChildren().addAll(header, compactNav);

        content.setPadding(new Insets(28, 32, 28, 32));
        contentScroll.setFitToWidth(true);
        contentScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        contentScroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        setTop(header);
        setLeft(sidebar);
        setCenter(contentScroll);
        widthProperty().addListener((obs, oldWidth, newWidth) -> updateResponsiveLayout(newWidth.doubleValue()));
        updateResponsiveLayout(getWidth());

        show("Overview");
    }

    private HBox header(Account account, Runnable onLogout) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label name = Ui.label(account.getOwnerName(), "sa-row-title");
        name.setStyle("-fx-font-weight: bold;");
        Label card = Ui.label(Account.maskCardNumber(account.getCardNumber()), "sa-muted-small");
        identity = new VBox(2, name, card);
        identity.setAlignment(Pos.CENTER_RIGHT);

        badge = Ui.label(account.getAccountType().toUpperCase(), "sa-badge");

        Button logout = Ui.button("Sign out", "sa-ghost");
        logout.setOnAction(e -> onLogout.run());

        HBox bar = new HBox(14, new LogoView(38), LogoView.wordmark(18), spacer, identity, badge, logout);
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

    private void updateResponsiveLayout(double width) {
        boolean useCompactNav = width < 900;
        if (useCompactNav != compact) {
            compact = useCompactNav;
            if (compact) {
                sidebar.getChildren().removeAll(navButtons.values());
                compactNav.getChildren().setAll(navButtons.values());
                navButtons.values().forEach(button -> {
                    button.setPrefWidth(116);
                    button.setMaxWidth(132);
                    button.setAlignment(Pos.CENTER);
                });
                setTop(compactHeader);
                setLeft(null);
            } else {
                compactNav.getChildren().clear();
                sidebar.getChildren().addAll(1, navButtons.values());
                navButtons.values().forEach(button -> {
                    button.setPrefWidth(Region.USE_COMPUTED_SIZE);
                    button.setMaxWidth(Double.MAX_VALUE);
                    button.setAlignment(Pos.CENTER_LEFT);
                });
                setTop(header);
                setLeft(sidebar);
            }
        }

        boolean tight = width < 620;
        identity.setVisible(!tight);
        identity.setManaged(!tight);
        badge.setVisible(!tight);
        badge.setManaged(!tight);
        header.setPadding(tight ? new Insets(10, 12, 10, 12) : new Insets(14, 28, 14, 28));
        content.setPadding(tight ? new Insets(16, 14, 16, 14) : new Insets(28, 32, 28, 32));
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
