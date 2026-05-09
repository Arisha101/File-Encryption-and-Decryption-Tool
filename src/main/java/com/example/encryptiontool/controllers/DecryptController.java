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
import java.security.PrivateKey;
import java.util.*;

public class DecryptController implements Initializable {

    @FXML private VBox dropZone, passwordPane, rsaPane;
    @FXML private ListView<String> fileList;
    @FXML private ComboBox<String> algorithmCombo;
    @FXML private PasswordField passwordField;
    @FXML private TextArea privateKeyArea;
    @FXML private Label statusLabel;
    @FXML private ProgressBar progressBar;

    private final ObservableList<String> fileItems = FXCollections.observableArrayList();
    private final List<File> selectedFiles = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        algorithmCombo.setItems(FXCollections.observableArrayList("AES-256", "AES-128", "RSA-2048", "RSA-4096"));
        algorithmCombo.setValue("AES-256");
        algorithmCombo.setOnAction(e -> updateUI());
        fileList.setItems(fileItems);
        setupDragDrop();
    }

    private void updateUI() {
        String algo = algorithmCombo.getValue();
        boolean isRsa = algo != null && algo.startsWith("RSA");
        passwordPane.setVisible(!isRsa); passwordPane.setManaged(!isRsa);
        rsaPane.setVisible(isRsa); rsaPane.setManaged(isRsa);
    }

    private void setupDragDrop() {
        dropZone.setOnDragOver(e -> { if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY); e.consume(); });
        dropZone.setOnDragDropped(e -> {
            if (e.getDragboard().hasFiles()) { addFiles(e.getDragboard().getFiles()); e.setDropCompleted(true); }
            e.consume();
        });
        dropZone.setOnDragEntered(e -> dropZone.getStyleClass().add("drop-zone-hover"));
        dropZone.setOnDragExited(e -> dropZone.getStyleClass().remove("drop-zone-hover"));
    }

    @FXML private void browseFiles() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Encrypted Files");
        fc.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Encrypted Files (*.enc)", "*.enc"),
            new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        List<File> files = fc.showOpenMultipleDialog(dropZone.getScene().getWindow());
        if (files != null) addFiles(files);
    }

    private void addFiles(List<File> files) {
        for (File f : files) {
            if (!selectedFiles.contains(f)) {
                selectedFiles.add(f);
                fileItems.add(f.getName() + "  [" + CryptoService.getInstance().formatFileSize(f.length()) + "]");
            }
        }
    }

    @FXML private void clearFiles() { selectedFiles.clear(); fileItems.clear(); statusLabel.setText(""); }

    @FXML private void loadPrivateKey() {
        List<String[]> keys = DatabaseService.getInstance().getKeys();
        List<String[]> rsaKeys = keys.stream().filter(k -> k[3].startsWith("PRIV:")).toList();
        if (rsaKeys.isEmpty()) { statusLabel.setText("No RSA private keys found in Key Manager."); return; }
        ChoiceDialog<String> dialog = new ChoiceDialog<>(rsaKeys.get(0)[1], rsaKeys.stream().map(k -> k[1]).toList());
        dialog.setTitle("Select Private Key");
        dialog.setHeaderText("Choose a stored RSA private key:");
        dialog.showAndWait().ifPresent(chosen ->
            rsaKeys.stream().filter(k -> k[1].equals(chosen)).findFirst().ifPresent(k ->
                privateKeyArea.setText(k[3].substring(5)) // remove "PRIV:"
            )
        );
    }

    @FXML private void decryptFiles() {
        if (selectedFiles.isEmpty()) { statusLabel.setText("⚠️ No files selected."); return; }
        String algo = algorithmCombo.getValue();
        boolean isRsa = algo.startsWith("RSA");

        if (!isRsa && passwordField.getText().isEmpty()) { statusLabel.setText("⚠️ Password is required."); return; }
        if (isRsa && privateKeyArea.getText().trim().isEmpty()) { statusLabel.setText("⚠️ RSA private key is required."); return; }

        progressBar.setVisible(true);
        progressBar.setProgress(-1);
        statusLabel.setText("⏳ Decrypting...");
        statusLabel.getStyleClass().removeAll("status-error", "status-success");

        Thread t = new Thread(() -> {
            int success = 0, fail = 0;
            CryptoService cs = CryptoService.getInstance();
            DatabaseService db = DatabaseService.getInstance();

            for (File file : selectedFiles) {
                try {
                    String outName = file.getName().endsWith(".enc")
                        ? file.getName().substring(0, file.getName().length() - 4)
                        : file.getName() + ".decrypted";
                    File outFile = new File(file.getParentFile(), outName);

                    if (!isRsa) {
                        // Read salt (first 16 bytes), rest is AES encrypted
                        byte[] salt = new byte[16];
                        java.io.File tmpFile = new java.io.File(file.getParentFile(), file.getName() + ".tmp");
                        try (java.io.FileInputStream fis = new java.io.FileInputStream(file);
                             java.io.FileOutputStream fos = new java.io.FileOutputStream(tmpFile)) {
                            int read = fis.read(salt);
                            if (read != 16) throw new Exception("Invalid file format.");
                            byte[] buf = new byte[4096];
                            while ((read = fis.read(buf)) != -1) fos.write(buf, 0, read);
                        }
                        javax.crypto.SecretKey key = cs.deriveAESKeyFromPassword(passwordField.getText(), salt);
                        cs.decryptFileAES(tmpFile, outFile, key);
                        tmpFile.delete();
                    } else {
                        PrivateKey privKey = cs.base64ToPrivateKey(privateKeyArea.getText().trim());
                        cs.decryptFileRSA(file, outFile, privKey);
                    }
                    db.addHistory("Decrypt", file.getName(), algo, "Success", cs.formatFileSize(file.length()));
                    success++;
                } catch (Exception ex) {
                    db.addHistory("Decrypt", file.getName(), algo, "Failed: " + ex.getMessage(), "N/A");
                    fail++;
                }
            }
            int fs = success, ff = fail;
            Platform.runLater(() -> {
                progressBar.setVisible(false);
                if (ff == 0) {
                    statusLabel.setText("✅ " + fs + " file(s) decrypted successfully!");
                    statusLabel.getStyleClass().add("status-success");
                } else {
                    statusLabel.setText("⚠️ " + fs + " succeeded, " + ff + " failed.");
                }
            });
        });
        t.setDaemon(true);
        t.start();
    }
}
