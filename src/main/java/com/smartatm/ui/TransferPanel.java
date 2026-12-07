package com.smartatm.ui;

import com.smartatm.exception.AccountNotFoundException;
import com.smartatm.exception.InsufficientFundsException;
import com.smartatm.model.Account;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Optional;

/** Bank-to-bank transfer with a confirmation step that shows who will receive the money. */
final class TransferPanel extends Panel {

    private static final long[] QUICK = {5_000, 10_000, 20_000, 50_000};

    private final TextField cardField = new TextField();
    private final TextField amountField = new TextField();
    private final ReceiptView receipt = new ReceiptView("Your receipt will print here.");
    private final VBox formCard;

    TransferPanel(Session s) {
        super(s);

        cardField.setPromptText("Recipient card number (16 digits)");
        cardField.getStyleClass().add("sa-field");
        Ui.restrictToDigits(cardField, 16);

        amountField.setPromptText("Amount in FCFA");
        amountField.getStyleClass().add("sa-field");
        Ui.restrictToDigits(amountField, 9);
        amountField.setOnAction(e -> transfer());

        Button go = Ui.button("Review transfer", "sa-primary");
        go.setMaxWidth(Double.MAX_VALUE);
        go.setOnAction(e -> transfer());

        formCard = Ui.card(14, Ui.label("RECIPIENT", "sa-eyebrow"), cardField,
                Ui.label("AMOUNT", "sa-eyebrow"), Ui.chips(QUICK, amountField), amountField, go);
        formCard.setPrefWidth(400);
        formCard.setMinWidth(360);
        formCard.setMaxWidth(420);

        VBox printer = Ui.card(12, Ui.label("RECEIPT", "sa-eyebrow"), receipt);

        HBox body = new HBox(20, formCard, printer);
        HBox.setHgrow(printer, Priority.ALWAYS);

        getChildren().addAll(heading("Transfer money", "Send money to another Smart ATM account."), body);
    }

    @Override
    void onShow() {
        cardField.clear();
        amountField.clear();
        receipt.hide();
    }

    private void reject(String message) {
        s.toast().show(message, false);
        Ui.shake(formCard);
    }

    private void transfer() {
        String toCard = cardField.getText().trim();
        long amount = Ui.parseAmount(amountField.getText());
        if (toCard.length() != 16) {
            reject("Enter the recipient's 16-digit card number.");
            return;
        }
        if (amount <= 0) {
            reject("Enter an amount to send.");
            return;
        }
        if (toCard.equals(s.account().getCardNumber())) {
            reject("You cannot transfer to your own account.");
            return;
        }

        Account recipient;
        try {
            recipient = s.bank().findAccount(toCard);
        } catch (AccountNotFoundException e) {
            reject("No account matches that card number.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm transfer");
        confirm.setHeaderText("Send " + Ui.money(amount) + " FCFA to " + recipient.getOwnerName() + "?");
        confirm.setContentText("Recipient card: " + Account.maskCardNumber(toCard)
                + "\nA transfer cannot be undone.");
        confirm.getDialogPane().getStylesheets().add(Ui.CSS);
        confirm.initOwner(getScene().getWindow());
        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isEmpty() || choice.get() != ButtonType.OK) {
            return;
        }

        try {
            s.bank().transfer(s.account(), toCard, amount);
            receipt.print(s.account(), "Transfer", amount, 0,
                    recipient.getOwnerName() + " (**" + toCard.substring(12) + ")");
            s.toast().show("Sent " + Ui.money(amount) + " FCFA to " + recipient.getOwnerName()
                    + ". New balance: " + Ui.money(s.account().getBalance()) + " FCFA", true);
            amountField.clear();
            cardField.clear();
        } catch (AccountNotFoundException | InsufficientFundsException | IllegalArgumentException e) {
            reject(e.getMessage());
        }
    }
}
