package com.ctrlx.desktop;

import com.ctrlx.server.Server;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Dashboard extends Application {
    private Socket socket;
    private Label statusBadge;
    private Label pcNameLabel;
    private Label activePinLabel;

    private VBox devicesContainer;
    private Label noDevicesLabel;

    @Override
    public void start(Stage stage) {
        startEmbeddedServerIfNeeded();
        Image appIcon = loadAppIcon();

        // Title Header
        Label title = new Label("CTRLX");
        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: white; -fx-letter-spacing: 1px;");

        HBox brandBox = new HBox(10);
        brandBox.setAlignment(Pos.CENTER_LEFT);
        if (appIcon != null) {
            ImageView headerIcon = new ImageView(appIcon);
            headerIcon.setFitWidth(32);
            headerIcon.setFitHeight(32);
            headerIcon.setPreserveRatio(true);
            headerIcon.setSmooth(true);
            brandBox.getChildren().add(headerIcon);
        }
        brandBox.getChildren().add(title);

        statusBadge = new Label("● Ready");
        statusBadge.setStyle(
                "-fx-background-color: rgba(16, 185, 129, 0.15); -fx-text-fill: #34d399; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 20; -fx-border-color: #059669; -fx-border-radius: 20; -fx-border-width: 1;");

        HBox header = new HBox(
                brandBox,
                createSpacer(),
                statusBadge);
        header.setAlignment(Pos.CENTER_LEFT);

        // PC Info & Security Cards (Clean, encapsulated)
        String hostName = getHostComputerName();
        String initialPin = Server.pairingManager.getOrCreateActivePin();

        // Card 1: PC Identity
        Label pcTitle = new Label("THIS PC");
        pcTitle.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #94a3b8; -fx-letter-spacing: 1px;");
        pcNameLabel = new Label("🖥️  " + hostName);
        pcNameLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #f8fafc;");
        Label pcSubtitle = new Label("Discoverable on local Wi-Fi");
        pcSubtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        VBox pcCard = new VBox(6, pcTitle, pcNameLabel, pcSubtitle);
        styleCard(pcCard);

        // Card 2: Security PIN
        Label pinTitle = new Label("PAIRING PIN");
        pinTitle.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #94a3b8; -fx-letter-spacing: 1px;");
        activePinLabel = new Label(initialPin);
        activePinLabel.setStyle(
                "-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #a78bfa; -fx-letter-spacing: 4px;");
        Label pinSubtitle = new Label("Enter in phone app to connect");
        pinSubtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        VBox pinCard = new VBox(6, pinTitle, activePinLabel, pinSubtitle);
        styleCard(pinCard);

        HBox infoCardsRow = new HBox(14, pcCard, pinCard);
        HBox.setHgrow(pcCard, Priority.ALWAYS);
        HBox.setHgrow(pinCard, Priority.ALWAYS);

        // Connected Devices Section
        Label devSectionTitle = new Label("CONNECTED DEVICES");
        devSectionTitle.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #64748b; -fx-letter-spacing: 1px;");

        devicesContainer = new VBox(8);
        noDevicesLabel = new Label("No devices connected yet. Open CTRLX on your phone to connect.");
        noDevicesLabel.setStyle("-fx-text-fill: #64748b; -fx-font-size: 13px; -fx-padding: 12;");
        devicesContainer.getChildren().add(noDevicesLabel);

        VBox devicesSection = new VBox(10, devSectionTitle, devicesContainer);
        devicesSection.setPadding(new Insets(16));
        styleCard(devicesSection);

        VBox root = new VBox(
                18,
                header,
                infoCardsRow,
                devicesSection);

        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0b0f19;");

        Scene scene = new Scene(root, 580, 390);
        stage.setTitle("CTRLX");
        if (appIcon != null) {
            stage.getIcons().add(appIcon);
        }
        stage.setScene(scene);
        stage.setMinWidth(480);
        stage.setMinHeight(340);

        stage.setOnCloseRequest(e -> shutdownAndExit());

        // Show splash screen while connecting to local server
        showSplashThenShowMain(stage, appIcon);

        // Connect automatically to local server
        new Thread(() -> {
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {
            }
            Platform.runLater(this::connectToServer);
        }).start();
    }

    private Image loadAppIcon() {
        try {
            java.io.InputStream iconStream = getClass().getResourceAsStream("/icon.png");
            if (iconStream != null) {
                return new Image(iconStream);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void showSplashThenShowMain(Stage mainStage, Image appIcon) {
        Stage splashStage = new Stage(StageStyle.TRANSPARENT);
        if (appIcon != null) {
            splashStage.getIcons().add(appIcon);
        }

        VBox card = new VBox(12);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(32, 44, 28, 44));
        card.setStyle(
                "-fx-background-color: #0b0f19; -fx-background-radius: 18; -fx-border-color: #1e293b; -fx-border-radius: 18; -fx-border-width: 1.5;");
        card.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.65)));

        if (appIcon != null) {
            ImageView logo = new ImageView(appIcon);
            logo.setFitWidth(84);
            logo.setFitHeight(84);
            logo.setPreserveRatio(true);
            logo.setSmooth(true);
            card.getChildren().add(logo);
        }

        Label appTitle = new Label("CTRLX");
        appTitle.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #f8fafc; -fx-letter-spacing: 2px;");

        Label appSubtitle = new Label("PC Remote");
        appSubtitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #38bdf8; -fx-letter-spacing: 1px;");

        // Sleek animated progress bar
        double barWidth = 180;
        Rectangle track = new Rectangle(barWidth, 4);
        track.setArcWidth(4);
        track.setArcHeight(4);
        track.setFill(Color.web("#1e293b"));

        Rectangle fill = new Rectangle(0, 4);
        fill.setArcWidth(4);
        fill.setArcHeight(4);
        fill.setFill(Color.web("#38bdf8"));

        StackPane progressBar = new StackPane(track, fill);
        progressBar.setAlignment(Pos.CENTER_LEFT);
        progressBar.setMaxWidth(barWidth);
        VBox.setMargin(progressBar, new Insets(10, 0, 0, 0));

        Label statusText = new Label("Starting receiver...");
        statusText.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        card.getChildren().addAll(appTitle, appSubtitle, progressBar, statusText);

        StackPane wrapper = new StackPane(card);
        wrapper.setPadding(new Insets(18));
        wrapper.setStyle("-fx-background-color: transparent;");
        wrapper.setOpacity(0);

        Scene splashScene = new Scene(wrapper, 340, 290, Color.TRANSPARENT);
        splashStage.setScene(splashScene);
        splashStage.centerOnScreen();
        splashStage.show();

        FadeTransition fadeIn = new FadeTransition(Duration.millis(220), wrapper);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        Timeline progressAnim = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(fill.widthProperty(), 0)),
                new KeyFrame(Duration.millis(1050), new KeyValue(fill.widthProperty(), barWidth))
        );
        progressAnim.setOnFinished(ev -> {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(200), wrapper);
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(done -> {
                splashStage.close();
                mainStage.show();
                mainStage.toFront();
            });
            fadeOut.play();
        });
        progressAnim.play();
    }

    private void styleCard(VBox box) {
        box.setPadding(new Insets(14));
        box.setStyle(
                "-fx-background-color: #131d31; -fx-background-radius: 10; -fx-border-color: #1e293b; -fx-border-radius: 10; -fx-border-width: 1;");
    }

    private javafx.scene.Node createSpacer() {
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void startEmbeddedServerIfNeeded() {
        if (isPortFree(6060)) {
            Thread t = new Thread(() -> {
                try {
                    Server.main(new String[0]);
                } catch (Exception e) {
                    System.err.println("Notice: Embedded server error: " + e.getMessage());
                }
            });
            t.setDaemon(true);
            t.start();
        }

        try {
            Server.pairingManager.addListener((deviceId, deviceName, pin) -> {
                Platform.runLater(() -> activePinLabel.setText(pin));
            });
        } catch (Throwable ignored) {
        }
    }

    private boolean isPortFree(int port) {
        try (ServerSocket s = new ServerSocket(port)) {
            return s.isBound();
        } catch (Exception e) {
            return false;
        }
    }

    private String getHostComputerName() {
        try {
            String name = System.getenv("COMPUTERNAME");
            if (name != null && !name.trim().isEmpty()) {
                return name;
            }
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception ignored) {
            return "Windows PC";
        }
    }

    void connectToServer() {
        new Thread(() -> {
            Socket newSocket = new Socket();

            try {
                newSocket.connect(new InetSocketAddress("127.0.0.1", 6060), 4000);

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                newSocket.getInputStream(),
                                StandardCharsets.UTF_8));

                PrintWriter writer = new PrintWriter(
                        newSocket.getOutputStream(),
                        true,
                        StandardCharsets.UTF_8);

                writer.println("{\"type\":\"HELLO\",\"version\":1}");

                String response = reader.readLine();
                if (response == null || !response.contains("\"WELCOME\"")) {
                    throw new Exception("Server handshake failed.");
                }

                socket = newSocket;

                String adminToken = findAdminToken();
                if (adminToken != null) {
                    writer.println("{\"type\":\"AUTH\",\"deviceId\":\"local-admin\",\"token\":\"" + adminToken + "\"}");
                }

                Platform.runLater(() -> {
                    statusBadge.setText("● Ready");
                    statusBadge.setStyle(
                            "-fx-background-color: rgba(16, 185, 129, 0.15); -fx-text-fill: #34d399; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 20; -fx-border-color: #059669; -fx-border-radius: 20; -fx-border-width: 1;");
                });

                String message;
                while ((message = reader.readLine()) != null) {
                    String received = message;

                    if (received.contains("\"type\":\"PAIR_PIN_NOTIFICATION\"")) {
                        Pattern pinPattern = Pattern.compile("\"pin\"\\s*:\\s*\"([0-9]{6})\"");
                        Matcher pinM = pinPattern.matcher(received);
                        String pin = pinM.find() ? pinM.group(1) : "------";
                        Platform.runLater(() -> activePinLabel.setText(pin));
                    } else if (received.contains("\"type\":\"DEVICES_UPDATE\"")) {
                        updateDevicesList(received);
                    }
                }

            } catch (Exception e) {
                Platform.runLater(() -> {
                    statusBadge.setText("● Offline");
                    statusBadge.setStyle(
                            "-fx-background-color: rgba(239, 68, 68, 0.15); -fx-text-fill: #f87171; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 20;");
                });
            } finally {
                try {
                    newSocket.close();
                } catch (Exception ignored) {
                }

                if (socket == newSocket) {
                    socket = null;
                }
            }
        }).start();
    }

    private void updateDevicesList(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray devices = root.getAsJsonArray("devices");

            Platform.runLater(() -> {
                devicesContainer.getChildren().clear();

                if (devices == null || devices.size() == 0) {
                    devicesContainer.getChildren().add(noDevicesLabel);
                    statusBadge.setText("● Ready");
                    statusBadge.setStyle(
                            "-fx-background-color: rgba(16, 185, 129, 0.15); -fx-text-fill: #34d399; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 20; -fx-border-color: #059669; -fx-border-radius: 20; -fx-border-width: 1;");
                    return;
                }

                int count = devices.size();
                statusBadge.setText("● " + count + " " + (count == 1 ? "Device" : "Devices") + " Connected");
                statusBadge.setStyle(
                        "-fx-background-color: rgba(56, 189, 248, 0.15); -fx-text-fill: #38bdf8; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 20; -fx-border-color: #0284c7; -fx-border-radius: 20; -fx-border-width: 1;");

                for (JsonElement el : devices) {
                    JsonObject d = el.getAsJsonObject();
                    String devName = d.has("deviceName") ? d.get("deviceName").getAsString() : "Mobile Device";

                    Label nameLbl = new Label(devName);
                    nameLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #f8fafc;");

                    Label statusLbl = new Label("● Connected");
                    statusLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #34d399;");

                    VBox info = new VBox(2, nameLbl, statusLbl);

                    HBox item = new HBox(info);
                    item.setAlignment(Pos.CENTER_LEFT);
                    item.setPadding(new Insets(10, 14, 10, 14));
                    item.setStyle("-fx-background-color: #1e293b; -fx-background-radius: 8;");

                    devicesContainer.getChildren().add(item);
                }
            });
        } catch (Exception ignored) {
        }
    }

    void disconnect() {
        Socket current = socket;
        socket = null;
        if (current != null) {
            try {
                current.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void stop() {
        shutdownAndExit();
    }

    private void shutdownAndExit() {
        try {
            disconnect();
            Server.stop();
        } catch (Exception ignored) {
        } finally {
            Platform.exit();
            System.exit(0);
        }
    }

    private String findAdminToken() {
        File[] candidates = new File[] {
                new File("server.token"),
                new File("../network-server/server.token"),
                new File(System.getProperty("user.home"), ".ctrlx/server.token")
        };
        for (File f : candidates) {
            if (f.exists()) {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(
                        new java.io.FileInputStream(f), StandardCharsets.UTF_8))) {
                    String line = r.readLine();
                    if (line != null && !line.trim().isEmpty()) {
                        return line.trim();
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
