package com.example.encryptiontool.controllers;

import javafx.animation.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    @FXML private Button btnDashboard, btnEncrypt, btnDecrypt, btnKeyManager, btnHistory, btnUserManual;
    @FXML private StackPane contentArea;
    @FXML private Label clockLabel, topBarTitle;
    @FXML private HBox titleBar;

    private Button activeBtn;
    private double dragOffsetX, dragOffsetY;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        activeBtn = btnDashboard;
        loadView("/fxml/Dashboard.fxml");
        startClock();
    }

    private void startClock() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm:ss");
        clockLabel.setText(LocalDateTime.now().format(fmt));
        Timeline tl = new Timeline(new KeyFrame(Duration.seconds(1), e ->
            clockLabel.setText(LocalDateTime.now().format(fmt))));
        tl.setCycleCount(Animation.INDEFINITE);
        tl.play();
    }

    // ── Title bar drag ──
    @FXML private void onTitleBarPressed(javafx.scene.input.MouseEvent e) {
        Stage stage = (Stage) titleBar.getScene().getWindow();
        dragOffsetX = e.getScreenX() - stage.getX();
        dragOffsetY = e.getScreenY() - stage.getY();
    }

    @FXML private void onTitleBarDragged(javafx.scene.input.MouseEvent e) {
        Stage stage = (Stage) titleBar.getScene().getWindow();
        stage.setX(e.getScreenX() - dragOffsetX);
        stage.setY(e.getScreenY() - dragOffsetY);
    }

    // ── Window controls ──
    @FXML private void minimizeWindow() {
        Stage stage = (Stage) titleBar.getScene().getWindow();
        stage.setIconified(true);
    }

    @FXML private void maximizeWindow() {
        Stage stage = (Stage) titleBar.getScene().getWindow();
        stage.setMaximized(!stage.isMaximized());
    }

    @FXML private void closeWindow() {
        Stage stage = (Stage) titleBar.getScene().getWindow();
        stage.close();
    }

    // ── Navigation ──
    @FXML private void showDashboard()  { activateNav(btnDashboard);  loadView("/fxml/Dashboard.fxml");  topBarTitle.setText("File Encryption & Decryption Tool"); }
    @FXML private void showEncrypt()    { activateNav(btnEncrypt);    loadView("/fxml/Encrypt.fxml");    topBarTitle.setText("Encrypt Files"); }
    @FXML private void showDecrypt()    { activateNav(btnDecrypt);    loadView("/fxml/Decrypt.fxml");    topBarTitle.setText("Decrypt Files"); }
    @FXML private void showKeyManager() { activateNav(btnKeyManager); loadView("/fxml/KeyManager.fxml"); topBarTitle.setText("Key Management"); }
    @FXML private void showHistory()    { activateNav(btnHistory);    loadView("/fxml/History.fxml");    topBarTitle.setText("History"); }
    @FXML private void showUserManual() { activateNav(btnUserManual); loadView("/fxml/UserManual.fxml"); topBarTitle.setText("User Manual"); }

    private void activateNav(Button btn) {
        if (activeBtn != null) activeBtn.getStyleClass().remove("nav-btn-active");
        btn.getStyleClass().add("nav-btn-active");
        activeBtn = btn;
    }

    private void loadView(String fxml) {
        try {
            javafx.scene.Node view = FXMLLoader.load(getClass().getResource(fxml));
            contentArea.getChildren().setAll(view);
            FadeTransition ft = new FadeTransition(Duration.millis(200), view);
            ft.setFromValue(0); ft.setToValue(1); ft.play();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void navigateToEncrypt()    { showEncrypt(); }
    public void navigateToDecrypt()    { showDecrypt(); }
    public void navigateToKeyManager() { showKeyManager(); }
}
