package com.smartatm.ui;

import com.smartatm.exception.AccountLockedException;
import com.smartatm.exception.InvalidPinException;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;

/** Change the PIN: the old PIN is checked first, so a stolen session cannot change it. */
final class PinPanel extends Panel {

    private final PasswordField oldField = new PasswordField();
    private final PasswordField newField = new PasswordField();
    private final PasswordField confirmField = new PasswordField();
    private final VBox formCard;

    PinPanel(Session s) {
        super(s);

        prepare(oldField, "Current PIN");
        prepare(newField, "New PIN (4 digits)");
        prepare(confirmField, "Repeat new PIN");
        confirmField.setOnAction(e -> change());

        Button go = Ui.button("Change PIN", "sa-primary");
        go.setMaxWidth(Double.MAX_VALUE);
        go.setOnAction(e -> change());

        formCard = Ui.card(14, Ui.label("SECURITY", "sa-eyebrow"), oldField, newField, confirmField, go);
        formCard.setPrefWidth(400);
        formCard.setMaxWidth(420);

        getChildren().addAll(
                heading("Change PIN", "Choose a 4-digit PIN that is hard to guess. Never share it."), formCard);
    }

    private static void prepare(PasswordField field, String prompt) {
        field.setPromptText(prompt);
        field.getStyleClass().add("sa-field");
        Ui.restrictToDigits(field, 4);
    }

    @Override
    void onShow() {
        oldField.clear();
        newField.clear();
        confirmField.clear();
    }

    private void reject(String message) {
        s.toast().show(message, false);
        Ui.shake(formCard);
    }

    private void change() {
        String oldPin = oldField.getText();
        String newPin = newField.getText();
        if (oldPin.length() != 4 || newPin.length() != 4) {
            reject("PINs must be exactly 4 digits.");
            return;
        }
        if (!newPin.equals(confirmField.getText())) {
            reject("The new PIN and its confirmation do not match.");
            return;
        }
        if (newPin.equals(oldPin)) {
            reject("Choose a PIN different from your current one.");
            return;
        }
        try {
            s.bank().changePin(s.account(), oldPin, newPin);
            s.toast().show("Your PIN has been changed.", true);
            onShow();
        } catch (InvalidPinException e) {
            reject(e.getMessage());
            oldField.clear();
        } catch (AccountLockedException e) {
            s.toast().show(e.getMessage(), false);
            s.logout().run();
        }
    }
}
