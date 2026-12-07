package com.smartatm.ui;

import com.smartatm.model.Account;
import com.smartatm.model.Transaction;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.List;

/** A paper receipt that slides out of the printer slot. */
final class ReceiptView extends StackPane {

    private final VBox paper = new VBox(6);
    private final Label body = Ui.label("", "sa-receipt-text");
    private final Label placeholder;

    ReceiptView(String placeholderText) {
        setAlignment(Pos.TOP_CENTER);
        Ui.clipToBounds(this);

        placeholder = Ui.label(placeholderText, "sa-muted");

        Label head = Ui.label("SMART ATM", "sa-receipt-head");
        Label sub = Ui.label("Secure self-service banking", "sa-receipt-text");
        Label rule1 = Ui.label("- - - - - - - - - - - - - - - -", "sa-receipt-text");
        Label rule2 = Ui.label("- - - - - - - - - - - - - - - -", "sa-receipt-text");
        Label thanks = Ui.label("Thank you for banking with us", "sa-receipt-text");
        paper.getChildren().addAll(head, sub, rule1, body, rule2, thanks);
        paper.getStyleClass().add("sa-receipt");
        paper.setAlignment(Pos.TOP_CENTER);
        paper.setMaxWidth(300);
        body.setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(placeholder, paper);
        hide();
    }

    void hide() {
        paper.setVisible(false);
        paper.setManaged(false);
        placeholder.setVisible(true);
        placeholder.setManaged(true);
    }

    /**
     * Prints a receipt for the account's most recent transaction.
     *
     * @param detail optional extra line (for example the transfer recipient), or null
     */
    void print(Account account, String operation, long amount, long fee, String detail) {
        List<Transaction> history = account.getAllTransactions();
        Transaction last = history.get(history.size() - 1);

        StringBuilder text = new StringBuilder();
        text.append(line("DATE", Ui.DATE_TIME.format(last.timestamp())));
        text.append(line("CARD", Account.maskCardNumber(account.getCardNumber())));
        text.append(line("TYPE", operation));
        text.append(line("AMOUNT", Ui.money(amount) + " FCFA"));
        if (fee > 0) {
            text.append(line("FEE", Ui.money(fee) + " FCFA"));
        }
        if (detail != null && !detail.isBlank()) {
            text.append(line("TO", detail));
        }
        text.append(line("BALANCE", Ui.money(last.balanceAfter()) + " FCFA"));
        text.append(line("REF", last.id()));
        body.setText(text.toString().stripTrailing());

        placeholder.setVisible(false);
        placeholder.setManaged(false);
        paper.setVisible(true);
        paper.setManaged(true);

        paper.setTranslateY(-320);
        TranslateTransition slide = new TranslateTransition(Duration.millis(700), paper);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);
        slide.play();
    }

    private static String line(String label, String value) {
        return String.format("%-9s%s%n", label, value).replace("\r\n", "\n");
    }
}
