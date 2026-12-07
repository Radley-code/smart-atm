package com.smartatm.ui;

import com.smartatm.model.Account;
import com.smartatm.model.Transaction;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Balance, today's withdrawal allowance and the latest activity. */
final class OverviewPanel extends Panel {

    private final Label balance = Ui.label("", "sa-balance");
    private final Label minimum = Ui.label("", "sa-muted");
    private final ProgressBar limitBar = new ProgressBar(0);
    private final Label limitText = Ui.label("", "sa-muted");
    private final VBox recent = new VBox();

    OverviewPanel(Session s) {
        super(s);
        Account account = s.account();

        VBox balanceCard = Ui.card(6, Ui.label("AVAILABLE BALANCE", "sa-eyebrow"), balance, minimum);

        limitBar.getStyleClass().add("sa-limit");
        limitBar.setMaxWidth(Double.MAX_VALUE);
        VBox limitCard = Ui.card(12, Ui.label("DAILY WITHDRAWAL LIMIT", "sa-eyebrow"), limitBar, limitText);

        Label owner = Ui.label(account.getOwnerName(), "sa-title");
        Label details = Ui.label(account.getAccountType() + " account  ·  "
                + Account.maskCardNumber(account.getCardNumber()), "sa-muted");
        VBox accountCard = Ui.card(8, Ui.label("ACCOUNT HOLDER", "sa-eyebrow"), owner, details);

        StackPane middle = Ui.responsiveRow(700, limitCard, accountCard);

        VBox recentCard = Ui.card(6, Ui.label("RECENT ACTIVITY", "sa-eyebrow"), recent);

        Button logout = Ui.button("Sign out", "sa-ghost");
        logout.setOnAction(e -> s.logout().run());
        FlowPane titleRow = new FlowPane(12, 12, heading("Overview", "Your account at a glance."), logout);
        titleRow.setMaxWidth(Double.MAX_VALUE);

        getChildren().addAll(titleRow, balanceCard, middle, recentCard);
        balance.setWrapText(true);
        widthProperty().addListener((obs, oldWidth, newWidth) ->
                balance.setStyle(newWidth.doubleValue() < 500 ? "-fx-font-size: 32px;" : ""));
    }

    @Override
    void onShow() {
        Account account = s.account();

        Ui.countUp(balance, account.getBalance(), " FCFA");
        minimum.setText(account.getMinimumBalance() > 0
                ? "Minimum balance to keep: " + Ui.money(account.getMinimumBalance()) + " FCFA"
                : "No minimum balance on this account");

        // The daily counter only resets on the next withdrawal, so ignore yesterday's figure here.
        long used = LocalDate.now().equals(account.getLastWithdrawalDate()) ? account.getWithdrawnToday() : 0;
        long limit = account.getDailyWithdrawalLimit();
        Ui.fillProgress(limitBar, (double) used / limit);
        limitText.setText(Ui.money(used) + " of " + Ui.money(limit) + " FCFA used today");

        recent.getChildren().clear();
        List<Transaction> latest = new ArrayList<>(s.bank().getMiniStatement(account));
        Collections.reverse(latest);
        if (latest.isEmpty()) {
            recent.getChildren().add(Ui.label("No activity yet.", "sa-muted"));
        }
        for (int i = 0; i < Math.min(3, latest.size()); i++) {
            HBox row = StatementPanel.row(latest.get(i));
            recent.getChildren().add(row);
            Ui.slideFadeIn(row, 12, 300, 220 + 90 * i);
        }
    }
}
