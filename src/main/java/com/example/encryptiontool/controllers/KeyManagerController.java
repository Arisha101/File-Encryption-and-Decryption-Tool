package com.example.encryptiontool.controllers;

import com.example.encryptiontool.services.CryptoService;
import com.example.encryptiontool.services.DatabaseService;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.security.KeyPair;
import java.util.*;

public class KeyManagerController implements Initializable {

    @FXML private TextField keyNameField, notesField;
    @FXML private ComboBox<String> algorithmCombo, keySizeCombo;
    @FXML private VBox keySizeBox;
    @FXML private TableView<KeyRow> keyTable;
    @FXML private TableColumn<KeyRow,String> colId, colName, colAlgorithm, colCreated, colNotes;
    @FXML private TextArea keyPreview;
    @FXML private Label genStatus;

    private final ObservableList<KeyRow> keyData = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        algorithmCombo.setItems(FXCollections.observableArrayList("AES", "RSA"));
        algorithmCombo.setValue("AES");
        keySizeCombo.setItems(FXCollections.observableArrayList("256-bit", "192-bit", "128-bit"));
        keySizeCombo.setValue("256-bit");

        algorithmCombo.setOnAction(e -> {
            boolean isRsa = "RSA".equals(algorithmCombo.getValue());
            keySizeBox.setVisible(!isRsa); keySizeBox.setManaged(!isRsa);
            if (isRsa) {
                keySizeCombo.setItems(FXCollections.observableArrayList("2048-bit", "4096-bit"));
                keySizeCombo.setValue("2048-bit");
            } else {
                keySizeCombo.setItems(FXCollections.observableArrayList("256-bit", "192-bit", "128-bit"));
                keySizeCombo.setValue("256-bit");
            }
            keySizeBox.setVisible(true); keySizeBox.setManaged(true);
        });

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colAlgorithm.setCellValueFactory(new PropertyValueFactory<>("algorithm"));
        colCreated.setCellValueFactory(new PropertyValueFactory<>("created"));
        colNotes.setCellValueFactory(new PropertyValueFactory<>("notes"));

        keyTable.setItems(keyData);
        keyTable.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (row != null) keyPreview.setText(row.getKeyData());
        });

        loadKeys();
    }

    private void loadKeys() {
        keyData.clear();
        for (String[] row : DatabaseService.getInstance().getKeys()) {
            keyData.add(new KeyRow(row[0], row[1], row[2], row[3], row[4], row[5]));
        }
    }

    @FXML private void generateKey() {
        String name = keyNameField.getText().trim();
        if (name.isEmpty()) { genStatus.setText("⚠️ Key name is required."); return; }

        String algo = algorithmCombo.getValue();
        String notes = notesField.getText().trim();
        CryptoService cs = CryptoService.getInstance();
        DatabaseService db = DatabaseService.getInstance();

        try {
            if ("AES".equals(algo)) {
                int keySize = keySizeCombo.getValue().startsWith("256") ? 256
                    : keySizeCombo.getValue().startsWith("192") ? 192 : 128;
                javax.crypto.SecretKey key = cs.generateAESKey(keySize);
                String keyB64 = cs.aesKeyToBase64(key);
                db.addKey(name, "AES-" + keySize, keyB64, notes);
                genStatus.setText("✅ AES-" + keySize + " key generated!");
            } else {
                int keySize = keySizeCombo.getValue().startsWith("4096") ? 4096 : 2048;
                KeyPair kp = cs.generateRSAKeyPair(keySize);
                String pub = cs.publicKeyToBase64(kp.getPublic());
                String priv = cs.privateKeyToBase64(kp.getPrivate());
                db.addKey(name + "-PUB", "RSA-" + keySize, "PUB:" + pub, notes + " (public key)");
                db.addKey(name + "-PRIV", "RSA-" + keySize, "PRIV:" + priv, notes + " (private key — keep safe!)");
                genStatus.setText("✅ RSA-" + keySize + " key pair generated! (2 keys saved)");
            }
            keyNameField.clear(); notesField.clear();
            loadKeys();
        } catch (Exception e) {
            genStatus.setText("❌ " + e.getMessage());
        }
    }

    @FXML private void deleteKey() {
        KeyRow selected = keyTable.getSelectionModel().getSelectedItem();
        if (selected == null) { genStatus.setText("⚠️ Select a key to delete."); return; }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
            "Delete key \"" + selected.getName() + "\"? This cannot be undone.", ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirm Delete");
        alert.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                DatabaseService.getInstance().deleteKey(Integer.parseInt(selected.getId()));
                loadKeys();
                keyPreview.clear();
                genStatus.setText("🗑 Key deleted.");
            }
        });
    }

    @FXML private void copyKeyData() {
        KeyRow selected = keyTable.getSelectionModel().getSelectedItem();
        if (selected == null) { genStatus.setText("⚠️ Select a key first."); return; }
        String data = selected.getKeyData();
        if (data.startsWith("PUB:")) data = data.substring(4);
        else if (data.startsWith("PRIV:")) data = data.substring(5);
        ClipboardContent cc = new ClipboardContent();
        cc.putString(data);
        Clipboard.getSystemClipboard().setContent(cc);
        genStatus.setText("📋 Key data copied to clipboard!");
    }

    // Table row model
    public static class KeyRow {
        private final String id, name, algorithm, keyData, created, notes;
        public KeyRow(String id, String name, String algorithm, String keyData, String created, String notes) {
            this.id = id; this.name = name; this.algorithm = algorithm;
            this.keyData = keyData; this.created = created; this.notes = notes;
        }
        public String getId() { return id; }
        public String getName() { return name; }
        public String getAlgorithm() { return algorithm; }
        public String getKeyData() { return keyData; }
        public String getCreated() { return created; }
        public String getNotes() { return notes; }
    }
}
