package com.example.encryptiontool.controllers;

import com.example.encryptiontool.services.DatabaseService;
import javafx.fxml.*;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

public class DashboardController implements Initializable {

    @FXML private Label encryptedCount, decryptedCount, keyCount;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        refresh();
    }

    private void refresh() {
        DatabaseService db = DatabaseService.getInstance();
        encryptedCount.setText(String.valueOf(db.getEncryptedCount()));
        decryptedCount.setText(String.valueOf(db.getDecryptedCount()));
        keyCount.setText(String.valueOf(db.getKeyCount()));
    }

    @FXML private void goEncrypt() { navigate("/fxml/Encrypt.fxml", "Encrypt Files"); }
    @FXML private void goDecrypt() { navigate("/fxml/Decrypt.fxml", "Decrypt Files"); }
    @FXML private void goKeyManager() { navigate("/fxml/KeyManager.fxml", "Key Management"); }

    private void navigate(String fxml, String title) {
        try {
            javafx.scene.Node current = encryptedCount.getScene().getRoot();
            // Find main controller and navigate
            javafx.stage.Stage stage = (javafx.stage.Stage) encryptedCount.getScene().getWindow();
            // Simple approach: reload the view in the content area
            javafx.scene.layout.StackPane contentArea = (javafx.scene.layout.StackPane)
                encryptedCount.getScene().lookup("#contentArea");
            if (contentArea != null) {
                javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource(fxml));
                javafx.scene.Node view = loader.load();
                contentArea.getChildren().setAll(view);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
