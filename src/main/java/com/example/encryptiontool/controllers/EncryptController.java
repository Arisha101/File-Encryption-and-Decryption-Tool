package com.example.encryptiontool.controllers;

import com.example.encryptiontool.services.CryptoService;
import com.example.encryptiontool.services.DatabaseService;
import javafx.application.Platform;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.net.URL;
import java.security.*;
import java.util.*;

public class EncryptController implements Initializable {

    @FXML private VBox dropZone, passwordPane, rsaPane, keySizeBox;
    @FXML private ListView<String> fileList;
    @FXML private ComboBox<String> algorithmCombo, keySizeCombo;
    @FXML private PasswordField passwordField, confirmPasswordField;
    @FXML private TextArea publicKeyArea;
    @FXML private Label statusLabel;
    @FXML private ProgressBar progressBar;

    private final ObservableList<String> fileItems = FXCollections.observableArrayList();
    private final List<File> selectedFiles = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        algorithmCombo.setItems(FXCollections.observableArrayList("AES-256", "AES-128", "RSA-2048", "RSA-4096"));
        algorithmCombo.setValue("AES-256");
        keySizeCombo.setItems(FXCollections.observableArrayList("256-bit", "192-bit", "128-bit"));
        keySizeCombo.setValue("256-bit");

        algorithmCombo.setOnAction(e -> updateUI());
        fileList.setItems(fileItems);

        setupDragDrop();
    }

    private void updateUI() {
        String algo = algorithmCombo.getValue();
        boolean isRsa = algo != null && algo.startsWith("RSA");
        passwordPane.setVisible(!isRsa);
        passwordPane.setManaged(!isRsa);
        rsaPane.setVisible(isRsa);
        rsaPane.setManaged(isRsa);
        keySizeBox.setVisible(!isRsa);
        keySizeBox.setManaged(!isRsa);
    }

    private void setupDragDrop() {
        dropZone.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        dropZone.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasFiles()) {
                addFiles(db.getFiles());
                e.setDropCompleted(true);
            }
            e.consume();
        });
        dropZone.setOnDragEntered(e -> dropZone.getStyleClass().add("drop-zone-hover"));
        dropZone.setOnDragExited(e -> dropZone.getStyleClass().remove("drop-zone-hover"));
    }

    @FXML private void browseFiles() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Files to Encrypt");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("All Files", "*.*"));
        List<File> files = fc.showOpenMultipleDialog(dropZone.getScene().getWindow());
        if (files != null) addFiles(files);
    }

    private void addFiles(List<File> files) {
        for (File f : files) {
            if (!selectedFiles.contains(f)) {
                selectedFiles.add(f);
                CryptoService cs = CryptoService.getInstance();
                fileItems.add(f.getName() + "  [" + cs.formatFileSize(f.length()) + "]");
            }
        }
    }

    @FXML private void clearFiles() {
        selectedFiles.clear();
        fileItems.clear();
        statusLabel.setText("");
    }

    @FXML private void loadPublicKey() {
        // Load from key manager - find stored RSA public keys
        List<String[]> keys = DatabaseService.getInstance().getKeys();
        List<String[]> rsaKeys = keys.stream().filter(k -> k[2].startsWith("RSA") && k[3].startsWith("PUB:")).toList();
        if (rsaKeys.isEmpty()) {
            statusLabel.setText("No RSA public keys found. Generate one in Key Manager.");
            return;
        }
        // Show selection dialog
        ChoiceDialog<String> dialog = new ChoiceDialog<>(rsaKeys.get(0)[1],
            rsaKeys.stream().map(k -> k[1]).toList());
        dialog.setTitle("Select Public Key");
        dialog.setHeaderText("Choose a stored RSA public key:");
        dialog.showAndWait().ifPresent(chosen -> {
            rsaKeys.stream().filter(k -> k[1].equals(chosen)).findFirst().ifPresent(k ->
                publicKeyArea.setText(k[3].substring(4)) // remove "PUB:" prefix
            );
        });
    }

    @FXML private void generateRSAPair() {
        try {
            String algo = algorithmCombo.getValue();
            int keySize = algo.contains("4096") ? 4096 : 2048;
            KeyPair kp = CryptoService.getInstance().generateRSAKeyPair(keySize);
            String pubKey = CryptoService.getInstance().publicKeyToBase64(kp.getPublic());
            String privKey = CryptoService.getInstance().privateKeyToBase64(kp.getPrivate());

            // Save to DB
            String name = "RSA-" + keySize + "-" + System.currentTimeMillis();
            DatabaseService db = DatabaseService.getInstance();
            db.addKey(name + "-PUB", algo, "PUB:" + pubKey, "Auto-generated public key");
            db.addKey(name + "-PRIV", algo, "PRIV:" + privKey, "Auto-generated private key (KEEP SAFE!)");

            publicKeyArea.setText(pubKey);
            statusLabel.setText("✅ RSA key pair generated and saved to Key Manager!");
        } catch (Exception e) {
            statusLabel.setText("❌ Error: " + e.getMessage());
        }
    }

    @FXML private void encryptFiles() {
        if (selectedFiles.isEmpty()) {
            statusLabel.setText("⚠️ No files selected.");
            return;
        }
        String algo = algorithmCombo.getValue();
        boolean isRsa = algo.startsWith("RSA");

        if (!isRsa) {
            String pass = passwordField.getText();
            String confirm = confirmPasswordField.getText();
            if (pass.isEmpty()) { statusLabel.setText("⚠️ Password is required."); return; }
            if (!pass.equals(confirm)) { statusLabel.setText("⚠️ Passwords do not match."); return; }
        } else {
            if (publicKeyArea.getText().trim().isEmpty()) { statusLabel.setText("⚠️ RSA public key is required."); return; }
        }

        progressBar.setVisible(true);
        progressBar.setProgress(-1); // indeterminate
        statusLabel.setText("⏳ Encrypting...");
        statusLabel.getStyleClass().removeAll("status-error", "status-success");

        Thread t = new Thread(() -> {
            int success = 0, fail = 0;
            CryptoService cs = CryptoService.getInstance();
            DatabaseService db = DatabaseService.getInstance();

            for (File file : selectedFiles) {
                try {
                    File outFile = new File(file.getParentFile(), file.getName() + ".enc");
                    if (!isRsa) {
                        byte[] salt = cs.generateSalt();
                        javax.crypto.SecretKey key = cs.deriveAESKeyFromPassword(passwordField.getText(), salt);
                        // Write salt + encrypted file
                        java.io.File tmpEncFile = new java.io.File(file.getParentFile(), file.getName() + ".tmp.enc");
                        cs.encryptFileAES(file, tmpEncFile, key);
                        // Prepend salt to output
                        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile);
                             java.io.FileInputStream saltFis = new java.io.FileInputStream(tmpEncFile)) {
                            fos.write(salt);
                            byte[] buf = new byte[4096]; int read;
                            while ((read = saltFis.read(buf)) != -1) fos.write(buf, 0, read);
                        }
                        tmpEncFile.delete();
                    } else {
                        PublicKey pubKey = cs.base64ToPublicKey(publicKeyArea.getText().trim());
                        cs.encryptFileRSA(file, outFile, pubKey);
                    }
                    db.addHistory("Encrypt", file.getName(), algo, "Success", cs.formatFileSize(file.length()));
                    success++;
                } catch (Exception ex) {
                    db.addHistory("Encrypt", file.getName(), algo, "Failed: " + ex.getMessage(), "N/A");
                    fail++;
                }
            }
            int finalSuccess = success, finalFail = fail;
            Platform.runLater(() -> {
                progressBar.setVisible(false);
                if (finalFail == 0) {
                    statusLabel.setText("✅ " + finalSuccess + " file(s) encrypted successfully!");
                    statusLabel.getStyleClass().add("status-success");
                } else {
                    statusLabel.setText("⚠️ " + finalSuccess + " succeeded, " + finalFail + " failed.");
                }
            });
        });
        t.setDaemon(true);
        t.start();
    }
}
