package com.smartatm.ui;

import com.smartatm.exception.CashUnavailableException;
import com.smartatm.exception.DailyLimitExceededException;
import com.smartatm.exception.InsufficientFundsException;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Map;
import java.util.stream.Collectors;

/** Cash withdrawal with notes sliding out of the dispenser and a printed receipt. */
final class WithdrawPanel extends Panel {

    private static final long[] QUICK = {10_000, 20_000, 50_000, 100_000, 200_000};

    private final TextField amountField = new TextField();
    private final Label feeInfo = Ui.label("", "sa-muted");
    private final DispenserView dispenser = new DispenserView();
    private final Label breakdown = Ui.label("", "sa-muted");
    private final ReceiptView receipt = new ReceiptView("Your receipt will print here.");
    private final VBox formCard;

    WithdrawPanel(Session s) {
        super(s);

        amountField.setPromptText("Amount in FCFA");
        amountField.getStyleClass().add("sa-field");
        Ui.restrictToDigits(amountField, 9);
        amountField.textProperty().addListener((obs, old, now) -> updateFeeInfo());
        amountField.setOnAction(e -> withdraw());

        Button go = Ui.button("Withdraw cash", "sa-primary");
        go.setMaxWidth(Double.MAX_VALUE);
        go.setOnAction(e -> withdraw());

        formCard = Ui.card(14, Ui.label("CHOOSE AN AMOUNT", "sa-eyebrow"),
                Ui.chips(QUICK, amountField), amountField, feeInfo, go);
        formCard.setPrefWidth(400);
        formCard.setMinWidth(360);
        formCard.setMaxWidth(420);

        breakdown.setMaxWidth(Double.MAX_VALUE);
        breakdown.setAlignment(Pos.CENTER);
        VBox machine = Ui.card(12, Ui.label("CASH DISPENSER", "sa-eyebrow"), dispenser, breakdown, receipt);

        HBox body = new HBox(20, formCard, machine);
        HBox.setHgrow(machine, Priority.ALWAYS);

        getChildren().addAll(
                heading("Withdraw cash", "We dispense 10 000, 5 000, 2 000 and 1 000 FCFA notes."), body);
    }

    @Override
    void onShow() {
        amountField.clear();
        dispenser.reset();
        breakdown.setText("");
        receipt.hide();
        updateFeeInfo();
    }

    private void updateFeeInfo() {
        long amount = Ui.parseAmount(amountField.getText());
        if (amount <= 0) {
            feeInfo.setText("Amounts must be a multiple of 1 000 FCFA.");
            return;
        }
        long fee = s.account().calculateWithdrawalFee(amount);
        feeInfo.setText(fee == 0
                ? "No fee on this account."
                : "Fee " + Ui.money(fee) + " FCFA  ·  total debit " + Ui.money(amount + fee) + " FCFA");
    }

    private void withdraw() {
        long amount = Ui.parseAmount(amountField.getText());
        if (amount <= 0) {
            s.toast().show("Enter an amount to withdraw.", false);
            Ui.shake(formCard);
            return;
        }
        try {
            long fee = s.account().calculateWithdrawalFee(amount);
            Map<Integer, Integer> notes = s.bank().withdraw(s.account(), amount);

            dispenser.play(notes);
            breakdown.setText(notes.entrySet().stream()
                    .map(e -> e.getValue() + " × " + Ui.money(e.getKey()))
                    .collect(Collectors.joining("   ·   ")));
            receipt.print(s.account(), "Withdrawal", amount, fee, null);
            s.toast().show("Please take your cash. New balance: "
                    + Ui.money(s.account().getBalance()) + " FCFA", true);
            amountField.clear();
        } catch (CashUnavailableException | InsufficientFundsException | DailyLimitExceededException e) {
            s.toast().show(e.getMessage(), false);
            Ui.shake(formCard);
        }
    }
}
