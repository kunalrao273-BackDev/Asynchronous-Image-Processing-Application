package com.image.imageprocessing;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class PasswordDialog extends Dialog<String> {

    private final PasswordField passwordField = new PasswordField();

    public PasswordDialog(String title, String content, String header) {
        setTitle(title);
        setHeaderText(header);
        setContentText(content);

        ButtonType okButton = new ButtonType(
                "Confirm", ButtonBar.ButtonData.OK_DONE
        );
        ButtonType cancelButton = new ButtonType(
                "Cancel", ButtonBar.ButtonData.CANCEL_CLOSE
        );
        getDialogPane().getButtonTypes().addAll(okButton, cancelButton);

        passwordField.setPromptText("Enter password...");
        passwordField.setPrefWidth(250);

        VBox content2 = new VBox(10,
                new Label(content), passwordField
        );
        content2.setPadding(new Insets(20));
        getDialogPane().setContent(content2);

        // Focus password field automatically
        Platform.runLater(passwordField::requestFocus);

        // Return password on confirm
        setResultConverter(button -> {
            if (button == okButton) {
                return passwordField.getText();
            }
            return null;
        });
    }
}