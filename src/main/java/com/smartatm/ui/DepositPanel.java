package com.smartatm.ui;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Cash deposit with an instantly printed receipt. */
final class DepositPanel extends Panel {

    private static final long[] QUICK = {5_000, 10_000, 25_000, 50_000, 100_000};

    private final TextField amountField = new TextField();
    private final ReceiptView receipt = new ReceiptView("Your receipt will print here.");
    private final VBox formCard;

    DepositPanel(Session s) {
        super(s);

        amountField.setPromptText("Amount in FCFA");
        amountField.getStyleClass().add("sa-field");
        Ui.restrictToDigits(amountField, 9);
        amountField.setOnAction(e -> deposit());

        Button go = Ui.button("Deposit cash", "sa-primary");
        go.setMaxWidth(Double.MAX_VALUE);
        go.setOnAction(e -> deposit());

        Label note = Ui.label("Deposits are credited instantly and appear in your statement.", "sa-muted");
        note.setWrapText(true);

        formCard = Ui.card(14, Ui.label("CHOOSE AN AMOUNT", "sa-eyebrow"),
                Ui.chips(QUICK, amountField), amountField, note, go);
        formCard.setPrefWidth(400);
        formCard.setMinWidth(360);
        formCard.setMaxWidth(420);

        VBox printer = Ui.card(12, Ui.label("RECEIPT", "sa-eyebrow"), receipt);

        HBox body = new HBox(20, formCard, printer);
        HBox.setHgrow(printer, Priority.ALWAYS);

        getChildren().addAll(heading("Deposit cash", "Add money to your account."), body);
    }

    @Override
    void onShow() {
        amountField.clear();
        receipt.hide();
    }

    private void deposit() {
        long amount = Ui.parseAmount(amountField.getText());
        if (amount <= 0) {
            s.toast().show("Enter an amount to deposit.", false);
            Ui.shake(formCard);
            return;
        }
        s.bank().deposit(s.account(), amount);
        receipt.print(s.account(), "Deposit", amount, 0, null);
        s.toast().show("Deposited " + Ui.money(amount) + " FCFA. New balance: "
                + Ui.money(s.account().getBalance()) + " FCFA", true);
        amountField.clear();
    }
}
