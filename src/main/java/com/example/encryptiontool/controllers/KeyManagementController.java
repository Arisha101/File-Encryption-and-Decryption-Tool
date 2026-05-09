package com.example.encryptiontool.controllers;

import com.example.encryptiontool.services.CryptoService;
import com.example.encryptiontool.services.DatabaseService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

import java.net.URL;
import java.security.KeyPair;
import java.util.List;
import java.util.ResourceBundle;

public class KeyManagementController implements Initializable {

    @FXML private TableView<String[]> keysTable;
    @FXML private TableColumn<String[], String> colId, colName, colAlgo, colCreated;
    @FXML private TextField keyNameField, importNameField, searchField;
    @FXML private ComboBox<String> algoCombo, keySizeCombo, importAlgoCombo;
    @FXML private TextArea importKeyArea;
    @FXML private Label statusLabel;

    private final CryptoService crypto = CryptoService.getInstance();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        algoCombo.setItems(FXCollections.observableArrayList("AES", "RSA"));
        algoCombo.getSelectionModel().selectFirst();
        keySizeCombo.setItems(FXCollections.observableArrayList("128-bit", "192-bit", "256-bit"));
        keySizeCombo.getSelectionModel().select(2);
        importAlgoCombo.setItems(FXCollections.observableArrayList("AES", "RSA-Public", "RSA-Private"));
        importAlgoCombo.getSelectionModel().selectFirst();

        setupTable();
        refreshKeys();

        searchField.textProperty().addListener((o, oldV, newV) -> filterKeys(newV));
    }

    private void setupTable() {
        colId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue()[0]));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue()[1]));
        colAlgo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue()[2]));
        colCreated.setCellValueFactory(c -> new SimpleStringProperty(c.getValue()[3]));
    }

    @FXML public void refreshKeys() {
        List<String[]> keys = DatabaseService.getInstance().getKeys();
        keysTable.setItems(FXCollections.observableArrayList(keys));
    }

    private void filterKeys(String query) {
        List<String[]> keys = DatabaseService.getInstance().getKeys();
        if (query == null || query.isEmpty()) {
            keysTable.setItems(FXCollections.observableArrayList(keys));
            return;
        }
        String lower = query.toLowerCase();
        keysTable.setItems(FXCollections.observableArrayList(
            keys.stream().filter(k -> k[1].toLowerCase().contains(lower) || k[2].toLowerCase().contains(lower)).toList()
        ));
    }

    @FXML private void generateKey() {
        String name = keyNameField.getText().trim();
        if (name.isEmpty()) { showStatus("Please enter a key name.", true); return; }
        String algo = algoCombo.getValue();
        try {
            String keyData;
            if ("AES".equals(algo)) {
                var key = crypto.generateAESKey(256);
                keyData = crypto.aesKeyToBase64(key);
                DatabaseService.getInstance().addKey(name, "AES-256", keyData);
            } else {
                KeyPair kp = crypto.generateRSAKeyPair(2048);
                String pub  = crypto.publicKeyToBase64(kp.getPublic());
                String priv = crypto.privateKeyToBase64(kp.getPrivate());
                keyData = pub + "|" + priv;
                DatabaseService.getInstance().addKey(name, "RSA-2048", keyData);
            }
            showStatus("✅ Key '" + name + "' generated successfully.", false);
            keyNameField.clear();
            refreshKeys();
        } catch (Exception e) {
            showStatus("❌ Failed: " + e.getMessage(), true);
        }
    }

    @FXML private void importKey() {
        String name = importNameField.getText().trim();
        String data = importKeyArea.getText().trim();
        String algo = importAlgoCombo.getValue();
        if (name.isEmpty() || data.isEmpty()) { showStatus("Fill all import fields.", true); return; }
        DatabaseService.getInstance().addKey(name, algo, data);
        showStatus("✅ Key '" + name + "' imported.", false);
        importNameField.clear(); importKeyArea.clear();
        refreshKeys();
    }

    @FXML private void viewKey() {
        String[] sel = keysTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showStatus("Select a key first.", true); return; }
        String data = DatabaseService.getInstance().getKeyData(sel[1]);
        if (data == null) return;
        String display = data.length() > 200 ? data.substring(0, 200) + "…" : data;
        Alert dlg = new Alert(Alert.AlertType.INFORMATION);
        dlg.setTitle("Key: " + sel[1]);
        dlg.setHeaderText("Algorithm: " + sel[2]);
        TextArea ta = new TextArea(display);
        ta.setEditable(false); ta.setWrapText(true); ta.setPrefRowCount(6);
        dlg.getDialogPane().setContent(ta);
        dlg.showAndWait();
    }

    @FXML private void copyKey() {
        String[] sel = keysTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showStatus("Select a key first.", true); return; }
        String data = DatabaseService.getInstance().getKeyData(sel[1]);
        if (data == null) return;
        ClipboardContent cc = new ClipboardContent();
        cc.putString(data);
        Clipboard.getSystemClipboard().setContent(cc);
        showStatus("Key copied to clipboard.", false);
    }

    @FXML private void deleteKey() {
        String[] sel = keysTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showStatus("Select a key first.", true); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Key");
        confirm.setHeaderText("Delete '" + sel[1] + "'?");
        confirm.setContentText("This action cannot be undone.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                DatabaseService.getInstance().deleteKey(Integer.parseInt(sel[0]));
                showStatus("Key deleted.", false);
                refreshKeys();
            }
        });
    }

    private void showStatus(String msg, boolean isError) {
        statusLabel.setText(msg);
        statusLabel.getStyleClass().removeAll("status-error", "status-success");
        statusLabel.getStyleClass().add(isError ? "status-error" : "status-success");
    }
}
