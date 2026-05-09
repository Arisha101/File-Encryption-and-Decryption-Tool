package com.example.encryptiontool.controllers;

import com.example.encryptiontool.services.DatabaseService;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.util.*;

public class HistoryController implements Initializable {

    @FXML private TableView<HistoryRow> historyTable;
    @FXML private TableColumn<HistoryRow,String> colId, colOperation, colFile, colAlgorithm, colStatus, colSize, colTimestamp;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterCombo;
    @FXML private Label countLabel;

    private final ObservableList<HistoryRow> allData = FXCollections.observableArrayList();
    private final ObservableList<HistoryRow> filteredData = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colOperation.setCellValueFactory(new PropertyValueFactory<>("operation"));
        colFile.setCellValueFactory(new PropertyValueFactory<>("fileName"));
        colAlgorithm.setCellValueFactory(new PropertyValueFactory<>("algorithm"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colSize.setCellValueFactory(new PropertyValueFactory<>("size"));
        colTimestamp.setCellValueFactory(new PropertyValueFactory<>("timestamp"));

        // Color rows by status
        historyTable.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(HistoryRow item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("row-success", "row-fail");
                if (item != null && !empty) {
                    if (item.getStatus().equals("Success")) getStyleClass().add("row-success");
                    else if (item.getStatus().startsWith("Failed")) getStyleClass().add("row-fail");
                }
            }
        });

        filterCombo.setItems(FXCollections.observableArrayList("All", "Encrypt", "Decrypt", "Success", "Failed"));
        filterCombo.setValue("All");
        filterCombo.setOnAction(e -> applyFilter());
        searchField.textProperty().addListener((obs, o, n) -> applyFilter());

        historyTable.setItems(filteredData);
        loadHistory();
    }

    private void loadHistory() {
        allData.clear();
        for (String[] row : DatabaseService.getInstance().getHistory()) {
            allData.add(new HistoryRow(row[0], row[1], row[2], row[3], row[4], row[5],
                row[6] == null ? "" : row[6]));
        }
        applyFilter();
    }

    private void applyFilter() {
        String search = searchField.getText().toLowerCase();
        String filter = filterCombo.getValue();
        filteredData.clear();
        for (HistoryRow row : allData) {
            boolean matchFilter = "All".equals(filter)
                || row.getOperation().equals(filter)
                || row.getStatus().startsWith(filter);
            boolean matchSearch = search.isEmpty()
                || row.getFileName().toLowerCase().contains(search)
                || row.getAlgorithm().toLowerCase().contains(search)
                || row.getStatus().toLowerCase().contains(search);
            if (matchFilter && matchSearch) filteredData.add(row);
        }
        countLabel.setText("Showing: " + filteredData.size() + " / Total: " + allData.size() + " records");
    }

    @FXML private void clearHistory() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Clear all history records?", ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirm Clear");
        alert.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                DatabaseService.getInstance().clearHistory();
                loadHistory();
            }
        });
    }

    @FXML private void refresh() { loadHistory(); }

    public static class HistoryRow {
        private final String id, operation, fileName, algorithm, status, timestamp, size;
        public HistoryRow(String id, String op, String fn, String alg, String st, String ts, String sz) {
            this.id=id; this.operation=op; this.fileName=fn; this.algorithm=alg;
            this.status=st; this.timestamp=ts; this.size=sz;
        }
        public String getId() { return id; }
        public String getOperation() { return operation; }
        public String getFileName() { return fileName; }
        public String getAlgorithm() { return algorithm; }
        public String getStatus() { return status; }
        public String getTimestamp() { return timestamp; }
        public String getSize() { return size; }
    }
}
