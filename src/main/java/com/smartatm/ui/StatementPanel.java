package com.smartatm.ui;

import com.smartatm.model.Transaction;
import com.smartatm.model.TransactionType;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The mini-statement: the last five transactions, newest first. */
final class StatementPanel extends Panel {

    private final VBox rows = new VBox();

    StatementPanel(Session s) {
        super(s);
        VBox card = Ui.card(6, Ui.label("LAST 5 TRANSACTIONS", "sa-eyebrow"), rows);
        getChildren().addAll(heading("Mini statement", "Your five most recent transactions, newest first."), card);
    }

    @Override
    void onShow() {
        rows.getChildren().clear();
        List<Transaction> latest = new ArrayList<>(s.bank().getMiniStatement(s.account()));
        Collections.reverse(latest);
        if (latest.isEmpty()) {
            rows.getChildren().add(Ui.label("No transactions yet.", "sa-muted"));
            return;
        }
        for (int i = 0; i < latest.size(); i++) {
            HBox row = row(latest.get(i));
            rows.getChildren().add(row);
            Ui.slideFadeIn(row, 14, 320, 90 * i);
        }
    }

    /** One line of history; also used by the overview panel. */
    static HBox row(Transaction t) {
        boolean credit = t.type() == TransactionType.DEPOSIT || t.type() == TransactionType.TRANSFER_IN;
        boolean debit = t.type() == TransactionType.WITHDRAWAL || t.type() == TransactionType.TRANSFER_OUT;

        Label icon = new Label(credit ? "↓" : debit ? "↑" : "•");
        icon.getStyleClass().addAll("sa-ico", credit ? "in" : debit ? "out" : "neutral");
        icon.setMinSize(38, 38);
        icon.setPrefSize(38, 38);
        icon.setAlignment(Pos.CENTER);

        Label description = Ui.label(t.description(), "sa-row-title");
        description.setWrapText(true);
        Label when = Ui.label(Ui.DATE_TIME.format(t.timestamp()) + "  ·  " + t.id(), "sa-muted-small");
        when.setWrapText(true);
        VBox text = new VBox(3, description, when);
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        String sign = credit ? "+ " : debit ? "− " : "";
        String amountText = t.amount() == 0 ? "—" : sign + Ui.money(t.amount()) + " FCFA";
        Label amount = Ui.label(amountText, credit ? "sa-in" : debit ? "sa-out" : "sa-muted");
        Label after = Ui.label("Balance " + Ui.money(t.balanceAfter()), "sa-muted-small");
        VBox numbers = new VBox(3, amount, after);
        numbers.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(14, icon, text, spacer, numbers);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("sa-row");
        return row;
    }
}
