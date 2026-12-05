package com.typingmaster.ui;

import com.typingmaster.multiplayer.GameClient;
import com.typingmaster.multiplayer.GameProtocol;
import com.typingmaster.multiplayer.GameServer;
import com.typingmaster.multiplayer.MultiplayerSession;
import com.typingmaster.util.PresetChallenges;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;
import javafx.util.Duration;

import java.io.IOException;
import java.util.List;

/**
 * MultiplayerView — Full UI for Online Multiplayer Race Feature
 *
 * Screens:
 *   LOBBY   → Create/Join challenge room
 *   WAITING → Host waits for guest
 *   RACE    → Live typing race (both players see same paragraph)
 *   RESULT  → Winner announcement + score comparison
 */
public class MultiplayerView extends StackPane implements MultiplayerSession.SessionListener {

    // ─── State Enum ───────────────────────────────────────────────────────────
    private enum Screen { LOBBY, WAITING, RACE, RESULT }

    // ─── Network ──────────────────────────────────────────────────────────────
    private GameServer    server;
    private GameClient    client;
    private MultiplayerSession session;

    // ─── UI Panes ─────────────────────────────────────────────────────────────
    private VBox  lobbyPane;
    private VBox  waitingPane;
    private VBox  racePane;
    private VBox  resultPane;

    // Lobby widgets
    private TextField  nameField;
    private TextField  codeInputField;
    private Label      roomCodeLabel;
    private Label      joinStatusLabel;
    private TextArea   lobbyLog;
    private Button     createBtn;
    private Button     joinBtn;
    private ComboBox<String> paragraphCombo;

    // Waiting widgets
    private Label waitCodeLabel;
    private Label waitStatusLabel;
    private double raceElapsedSeconds = 0;

    // Race widgets
    private TextFlow   textFlow;
    private Label      timerLabel;
    private Label      myWpmLabel;
    private Label      myAccLabel;
    private Label      myMistakesLabel;
    private Label      oppWpmLabel;
    private Label      oppAccLabel;
    private Label      oppStatusLabel;
    private ProgressBar myProgressBar;
    private ProgressBar oppProgressBar;
    private VirtualKeyboardView keyboard;

    // Countdown overlay
    private StackPane  countdownOverlay;
    private Label      countdownLabel;

    // Result widgets
    private Label      winnerLabel;
    private Label      myResultLabel;
    private Label      oppResultLabel;
    private Button     playAgainBtn;
    private Button     backBtn;

    // ─── Paragraph state ──────────────────────────────────────────────────────
    private String       paragraphText   = "";
    private Text[]       textNodes;      // one Text node per character
    private int          lastRenderedIdx = -1;

    // ─── Constructor ──────────────────────────────────────────────────────────
    public MultiplayerView() {
        getStyleClass().add("content-area");
        setVisible(false);

        buildLobbyPane();
        buildWaitingPane();
        buildRacePane();
        buildResultPane();
        buildCountdownOverlay();

        getChildren().addAll(lobbyPane, waitingPane, racePane, resultPane, countdownOverlay);

        showScreen(Screen.LOBBY);

        // Keyboard input for race
        setFocusTraversable(true);
        addEventFilter(KeyEvent.KEY_TYPED, this::handleKeyTyped);
        addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPressed);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  BUILD LOBBY PANE
    // ══════════════════════════════════════════════════════════════════════════
    private void buildLobbyPane() {
        lobbyPane = new VBox(20);
        lobbyPane.setPadding(new Insets(40, 60, 40, 60));
        lobbyPane.setAlignment(Pos.TOP_CENTER);
        lobbyPane.getStyleClass().add("view-root");

        // Title
        Label title = new Label("🌐 MULTIPLAYER RACE");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #00d2d3;");

        Label subtitle = new Label("Challenge a friend on the same LAN / WiFi network");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #94a3b8;");

        // Player name row
        HBox nameRow = new HBox(10);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        nameRow.setMaxWidth(500);
        Label nameLbl = new Label("Your Name:");
        nameLbl.setStyle("-fx-text-fill: #cbd5e1; -fx-min-width: 110px;");
        nameField = new TextField("Player1");
        nameField.setMaxWidth(220);
        nameField.getStyleClass().add("text-field-dark");
        nameRow.getChildren().addAll(nameLbl, nameField);

        // Paragraph chooser
        HBox paraRow = new HBox(10);
        paraRow.setAlignment(Pos.CENTER_LEFT);
        paraRow.setMaxWidth(500);
        Label paraLbl = new Label("Paragraph:");
        paraLbl.setStyle("-fx-text-fill: #cbd5e1; -fx-min-width: 110px;");
        paragraphCombo = new ComboBox<>();
        paragraphCombo.setMaxWidth(380);
        List<com.typingmaster.model.TypingChallenge> presets = PresetChallenges.getDefaults();
        for (com.typingmaster.model.TypingChallenge ch : presets) {
            paragraphCombo.getItems().add(ch.getTitle());
        }
        paragraphCombo.getSelectionModel().selectFirst();
        paragraphCombo.getStyleClass().add("combo-dark");
        paraRow.getChildren().addAll(paraLbl, paragraphCombo);

        // ── Create Challenge Card ──
        VBox createCard = new VBox(10);
        createCard.setPadding(new Insets(14));
        createCard.getStyleClass().add("dsa-card");
        createCard.setMaxWidth(500);

        Label createTitle = new Label("🏠  Create a Challenge Room (Host)");
        createTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #f1f5f9;");

        Label createDesc = new Label("Start a room and share the 8-character code with your friend.");
        createDesc.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");

        createBtn = new Button("🚀  Create Challenge");
        createBtn.getStyleClass().addAll("action-btn", "btn-primary");
        createBtn.setMaxWidth(Double.MAX_VALUE);
        createBtn.setOnAction(e -> doCreateChallenge());

        roomCodeLabel = new Label("—");
        roomCodeLabel.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #fbbf24;" +
                               "-fx-font-family: monospace;");
        roomCodeLabel.setAlignment(Pos.CENTER);

        Button copyBtn = new Button("📋 Copy Code");
        copyBtn.getStyleClass().add("action-btn");
        copyBtn.setOnAction(e -> {
            if (!"—".equals(roomCodeLabel.getText())) {
                javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
                content.putString(roomCodeLabel.getText());
                javafx.scene.input.Clipboard.getSystemClipboard().setContent(content);
                copyBtn.setText("✅ Copied!");
                new Timeline(new KeyFrame(Duration.seconds(2), ev -> copyBtn.setText("📋 Copy Code"))).play();
            }
        });

        createCard.getChildren().addAll(createTitle, createDesc, createBtn, roomCodeLabel, copyBtn);

        // ── Join Challenge Card ──
        VBox joinCard = new VBox(10);
        joinCard.setPadding(new Insets(14));
        joinCard.getStyleClass().add("dsa-card");
        joinCard.setMaxWidth(500);

        Label joinTitle = new Label("🔗  Join a Challenge Room (Guest)");
        joinTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #f1f5f9;");

        Label joinDesc = new Label("Enter the 8-character room code (or host IP like 192.168.x.x) from your friend.");
        joinDesc.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");

        HBox joinRow = new HBox(10);
        joinRow.setAlignment(Pos.CENTER_LEFT);
        codeInputField = new TextField();
        codeInputField.setPromptText("Enter 8-char room code");
        codeInputField.setMaxWidth(260);
        codeInputField.getStyleClass().add("text-field-dark");
        codeInputField.setStyle("-fx-font-family: monospace; -fx-font-size: 14px;");
        codeInputField.setOnAction(e -> doJoinChallenge());

        joinBtn = new Button("🔌  Join");
        joinBtn.getStyleClass().addAll("action-btn", "btn-secondary");
        joinBtn.setOnAction(e -> doJoinChallenge());

        joinRow.getChildren().addAll(codeInputField, joinBtn);

        joinStatusLabel = new Label("");
        joinStatusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #f87171;");
        joinStatusLabel.setWrapText(true);

        joinCard.getChildren().addAll(joinTitle, joinDesc, joinRow, joinStatusLabel);

        // ── Log area ──
        lobbyLog = new TextArea();
        lobbyLog.setEditable(false);
        lobbyLog.setPrefHeight(90);
        lobbyLog.setMaxWidth(500);
        lobbyLog.setStyle("-fx-control-inner-background: #0f172a; -fx-text-fill: #94a3b8;" +
                          "-fx-font-family: monospace; -fx-font-size: 11px;");
        lobbyLog.setText("— Multiplayer ready. Create or join a room. —\n");

        lobbyPane.setPadding(new Insets(24, 48, 24, 48));
        lobbyPane.setSpacing(14);
        lobbyPane.getChildren().addAll(title, subtitle, nameRow, paraRow, createCard, joinCard, lobbyLog);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  BUILD WAITING PANE
    // ══════════════════════════════════════════════════════════════════════════
    private void buildWaitingPane() {
        waitingPane = new VBox(20);
        waitingPane.setAlignment(Pos.CENTER);
        waitingPane.setPadding(new Insets(60));
        waitingPane.getStyleClass().add("view-root");

        Label wTitle = new Label("⏳ Waiting for Opponent...");
        wTitle.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #00d2d3;");

        waitCodeLabel = new Label("");
        waitCodeLabel.setStyle("-fx-font-size: 36px; -fx-font-weight: bold; -fx-text-fill: #fbbf24;" +
                               "-fx-font-family: monospace;");

        waitStatusLabel = new Label("Share the room code with your friend. Game starts when they join.");
        waitStatusLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #94a3b8;");
        waitStatusLabel.setTextAlignment(TextAlignment.CENTER);
        waitStatusLabel.setWrapText(true);

        Button waitCopyBtn = new Button("📋 Copy Room Code");
        waitCopyBtn.getStyleClass().addAll("action-btn", "btn-primary");
        waitCopyBtn.setOnAction(e -> {
            String c = waitCodeLabel.getText();
            if (c != null && !c.isEmpty() && !"—".equals(c)) {
                javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
                content.putString(c);
                javafx.scene.input.Clipboard.getSystemClipboard().setContent(content);
                waitCopyBtn.setText("✅ Copied: " + c);
                new Timeline(new KeyFrame(Duration.seconds(2), ev -> waitCopyBtn.setText("📋 Copy Room Code"))).play();
            }
        });

        Button waitCancelBtn = new Button("✖ Cancel / Back");
        waitCancelBtn.getStyleClass().add("action-btn");
        waitCancelBtn.setOnAction(e -> resetToLobby());

        HBox waitBtns = new HBox(14, waitCopyBtn, waitCancelBtn);
        waitBtns.setAlignment(Pos.CENTER);

        // Pulsing animation on code label
        FadeTransition pulse = new FadeTransition(Duration.millis(800), waitCodeLabel);
        pulse.setFromValue(1.0);
        pulse.setToValue(0.5);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.play();

        waitingPane.getChildren().addAll(wTitle, waitCodeLabel, waitStatusLabel, waitBtns);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  BUILD RACE PANE
    // ══════════════════════════════════════════════════════════════════════════
    private void buildRacePane() {
        racePane = new VBox(12);
        racePane.setPadding(new Insets(16, 24, 16, 24));
        racePane.getStyleClass().add("view-root");

        // ── Top HUD bar ──
        HBox hud = new HBox(16);
        hud.setAlignment(Pos.CENTER_LEFT);
        hud.setPadding(new Insets(0, 0, 8, 0));

        VBox myHud = buildStatCard("YOU", "My Stats");
        timerLabel    = findLabel(myHud, "⏱");
        myWpmLabel    = findLabel(myHud, "WPM");
        myAccLabel    = findLabel(myHud, "Acc");
        myMistakesLabel = findLabel(myHud, "Err");

        VBox oppHud = buildStatCard("OPP", "Opponent Stats");
        oppWpmLabel   = findLabel(oppHud, "WPM");
        oppAccLabel   = findLabel(oppHud, "Acc");
        oppStatusLabel = new Label("Waiting...");
        oppStatusLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #fbbf24;");

        // Rebuild hudcards properly
        myHud  = buildRaceHUDCard(true);
        oppHud = buildRaceHUDCard(false);

        Region midSpacer = new Region();
        HBox.setHgrow(midSpacer, Priority.ALWAYS);
        hud.getChildren().addAll(myHud, midSpacer, oppHud);

        // ── Progress race track ──
        GridPane progressGrid = new GridPane();
        progressGrid.setHgap(8);
        progressGrid.setVgap(4);

        Label myTrackLbl = new Label("⌨ You");
        myTrackLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #00d2d3; -fx-min-width: 60px;");
        myProgressBar = new ProgressBar(0);
        myProgressBar.setMaxWidth(Double.MAX_VALUE);
        myProgressBar.getStyleClass().add("my-progress");
        myProgressBar.setStyle("-fx-accent: #00d2d3;");

        Label oppTrackLbl = new Label("👤 Opp");
        oppTrackLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #f97316; -fx-min-width: 60px;");
        oppProgressBar = new ProgressBar(0);
        oppProgressBar.setMaxWidth(Double.MAX_VALUE);
        oppProgressBar.getStyleClass().add("opp-progress");
        oppProgressBar.setStyle("-fx-accent: #f97316;");

        GridPane.setHgrow(myProgressBar, Priority.ALWAYS);
        GridPane.setHgrow(oppProgressBar, Priority.ALWAYS);
        progressGrid.add(myTrackLbl,    0, 0);
        progressGrid.add(myProgressBar, 1, 0);
        progressGrid.add(oppTrackLbl,   0, 1);
        progressGrid.add(oppProgressBar,1, 1);
        progressGrid.setMaxWidth(Double.MAX_VALUE);

        // ── Typing text flow ──
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(160);
        scrollPane.setStyle("-fx-background-color: #0f172a; -fx-background: #0f172a;");

        textFlow = new TextFlow();
        textFlow.setPadding(new Insets(14));
        textFlow.setStyle("-fx-background-color: #0f172a;");
        textFlow.setLineSpacing(6);
        textFlow.setTextAlignment(TextAlignment.LEFT);
        scrollPane.setContent(textFlow);

        // ── Virtual keyboard ──
        keyboard = new VirtualKeyboardView();

        racePane.getChildren().addAll(hud, progressGrid, scrollPane, keyboard);
    }

    private VBox buildRaceHUDCard(boolean isMe) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(10, 16, 10, 16));
        card.getStyleClass().add("dsa-card");
        card.setMinWidth(200);

        String color = isMe ? "#00d2d3" : "#f97316";
        Label headerLbl = new Label(isMe ? "⌨  YOU" : "👤  OPPONENT");
        headerLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");

        if (isMe) {
            timerLabel      = new Label("60s");
            myWpmLabel      = new Label("0 WPM");
            myAccLabel      = new Label("100% Acc");
            myMistakesLabel = new Label("0 Err");
            styleHudLabel(timerLabel);
            styleHudLabel(myWpmLabel);
            styleHudLabel(myAccLabel);
            styleHudLabel(myMistakesLabel);
            card.getChildren().addAll(headerLbl, timerLabel, myWpmLabel, myAccLabel, myMistakesLabel);
        } else {
            oppWpmLabel    = new Label("0 WPM");
            oppAccLabel    = new Label("100% Acc");
            oppStatusLabel = new Label("Racing...");
            styleHudLabel(oppWpmLabel);
            styleHudLabel(oppAccLabel);
            oppStatusLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #fbbf24;");
            card.getChildren().addAll(headerLbl, oppWpmLabel, oppAccLabel, oppStatusLabel);
        }

        return card;
    }

    private void styleHudLabel(Label l) {
        l.setStyle("-fx-font-size: 13px; -fx-text-fill: #f1f5f9; -fx-font-family: monospace;");
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  BUILD RESULT PANE
    // ══════════════════════════════════════════════════════════════════════════
    private void buildResultPane() {
        resultPane = new VBox(24);
        resultPane.setAlignment(Pos.CENTER);
        resultPane.setPadding(new Insets(60));
        resultPane.getStyleClass().add("view-root");

        winnerLabel = new Label("🏆 ...");
        winnerLabel.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: #fbbf24;");

        myResultLabel  = new Label("");
        oppResultLabel = new Label("");
        for (Label l : new Label[]{myResultLabel, oppResultLabel}) {
            l.setStyle("-fx-font-size: 15px; -fx-text-fill: #cbd5e1; -fx-font-family: monospace;");
        }

        playAgainBtn = new Button("🔄  Play Again");
        playAgainBtn.getStyleClass().addAll("action-btn", "btn-primary");
        playAgainBtn.setOnAction(e -> resetToLobby());

        backBtn = new Button("🏠  Back to Menu");
        backBtn.getStyleClass().add("action-btn");
        backBtn.setOnAction(e -> resetToLobby());

        HBox btnRow = new HBox(16, playAgainBtn, backBtn);
        btnRow.setAlignment(Pos.CENTER);

        resultPane.getChildren().addAll(winnerLabel, myResultLabel, oppResultLabel, btnRow);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  BUILD COUNTDOWN OVERLAY
    // ══════════════════════════════════════════════════════════════════════════
    private void buildCountdownOverlay() {
        countdownOverlay = new StackPane();
        countdownOverlay.setStyle("-fx-background-color: rgba(2,10,25,0.85);");
        countdownOverlay.setVisible(false);
        countdownOverlay.setMouseTransparent(true);

        countdownLabel = new Label("3");
        countdownLabel.setStyle("-fx-font-size: 120px; -fx-font-weight: bold; -fx-text-fill: #00d2d3;");

        countdownOverlay.getChildren().add(countdownLabel);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  ACTIONS: CREATE / JOIN
    // ══════════════════════════════════════════════════════════════════════════
    private void doCreateChallenge() {
        String playerName = nameField.getText().trim();
        if (playerName.isEmpty()) playerName = "Host";
        joinStatusLabel.setText("");

        int paraIdx = paragraphCombo.getSelectionModel().getSelectedIndex();
        List<com.typingmaster.model.TypingChallenge> presets = PresetChallenges.getDefaults();
        String chosenParagraph = presets.get(Math.max(0, paraIdx)).getText();

        createBtn.setDisable(true);
        joinBtn.setDisable(true);

        final String finalPlayerName = playerName;
        new Thread(() -> {
            try {
                server = new GameServer(finalPlayerName, chosenParagraph);
                server.setEventCallback(msg -> Platform.runLater(() -> lobbyLog.appendText("[Server] " + msg + "\n")));
                server.start();

                String localIp = GameProtocol.getLocalIP();
                int boundPort = server.getPort();
                String code = GameProtocol.encodeRoomCode(localIp, boundPort);

                Platform.runLater(() -> {
                    roomCodeLabel.setText(code);
                    lobbyLog.appendText("Room created! Code: " + code + "\n");
                    lobbyLog.appendText("Your IP: " + localIp + " | Port: " + boundPort + "\n");
                    waitCodeLabel.setText(code);
                    waitStatusLabel.setText("Share this code with your friend (LAN IP: " + localIp + ":" + boundPort + "). Game starts automatically when they join.");
                    showScreen(Screen.WAITING);
                });

                // Host also connects as a client (slot-0)
                Thread.sleep(300);
                GameClient hostClient = new GameClient();
                client = hostClient;
                session = new MultiplayerSession(hostClient);
                session.setListener(this);
                hostClient.connect("127.0.0.1", boundPort, finalPlayerName);

                Platform.runLater(() -> lobbyLog.appendText("Host connected as client.\n"));

            } catch (Exception ex) {
                Platform.runLater(() -> {
                    if (server != null) {
                        server.shutdown();
                        server = null;
                    }
                    lobbyLog.appendText("ERROR: " + ex.getMessage() + "\n");
                    joinStatusLabel.setText("Could not create room: " + ex.getMessage());
                    createBtn.setDisable(false);
                    joinBtn.setDisable(false);
                    roomCodeLabel.setText("—");
                    showScreen(Screen.LOBBY);
                });
            }
        }, "CreateChallenge-thread").start();
    }

    private void doJoinChallenge() {
        String playerName = nameField.getText().trim();
        if (playerName.isEmpty()) playerName = "Guest";
        joinStatusLabel.setText("");

        String rawCode = codeInputField.getText().trim();
        String[] decoded = GameProtocol.decodeRoomCode(rawCode);
        if (decoded == null) {
            String errMsg = "Invalid room code \"" + rawCode + "\". Enter the 8-char code shown on host screen (or host IP).";
            joinStatusLabel.setText(errMsg);
            lobbyLog.appendText(errMsg + "\n");
            return;
        }

        String code = rawCode.toUpperCase();
        String ip   = decoded[0];
        int    port;
        try { port = Integer.parseInt(decoded[1]); }
        catch (NumberFormatException ex) {
            joinStatusLabel.setText("Invalid port in room code.");
            lobbyLog.appendText("Invalid port in code.\n");
            return;
        }

        createBtn.setDisable(true);
        joinBtn.setDisable(true);
        joinStatusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #fbbf24;");
        joinStatusLabel.setText("Connecting to " + ip + ":" + port + " ...");
        lobbyLog.appendText("Connecting to " + ip + ":" + port + " ...\n");

        final String finalPlayerName = playerName;
        final int    finalPort       = port;
        new Thread(() -> {
            try {
                GameClient guestClient = new GameClient();
                client = guestClient;
                session = new MultiplayerSession(guestClient);
                session.setListener(this);
                guestClient.connect(ip, finalPort, finalPlayerName);

                Platform.runLater(() -> {
                    joinStatusLabel.setText("");
                    lobbyLog.appendText("Connected! Waiting for host to start...\n");
                    waitCodeLabel.setText(code);
                    waitStatusLabel.setText("Connected to host (" + ip + "). Game will start when countdown begins.");
                    showScreen(Screen.WAITING);
                });

            } catch (IOException ex) {
                Platform.runLater(() -> {
                    String err = "Cannot connect to " + ip + ":" + finalPort + " (" + ex.getMessage() + ")";
                    joinStatusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #f87171;");
                    joinStatusLabel.setText(err);
                    lobbyLog.appendText(err + "\n");
                    createBtn.setDisable(false);
                    joinBtn.setDisable(false);
                });
            }
        }, "JoinChallenge-thread").start();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  SessionListener — callbacks from MultiplayerSession (called on FX thread)
    // ══════════════════════════════════════════════════════════════════════════
    @Override
    public void onCountdown(int secondsLeft) {
        countdownLabel.setText(secondsLeft == 0 ? "GO!" : String.valueOf(secondsLeft));
        countdownOverlay.setVisible(true);

        // Zoom animation
        ScaleTransition st = new ScaleTransition(Duration.millis(600), countdownLabel);
        st.setFromX(1.4); st.setFromY(1.4);
        st.setToX(1.0);   st.setToY(1.0);
        st.play();
    }

    @Override
    public void onStart(String text) {
        paragraphText = text;
        buildTextFlow(text);
        showScreen(Screen.RACE);

        // Hide countdown overlay after short delay
        new Timeline(new KeyFrame(Duration.millis(600), e -> countdownOverlay.setVisible(false))).play();

        // Update progress bars to 0
        raceElapsedSeconds = 0;
        myProgressBar.setProgress(0);
        oppProgressBar.setProgress(0);
        timerLabel.setText("60s");
        myWpmLabel.setText("0 WPM");
        myAccLabel.setText("100% Acc");
        myMistakesLabel.setText("0 Err");
        oppWpmLabel.setText("0 WPM");
        oppAccLabel.setText("100% Acc");
        oppStatusLabel.setText("Racing...");

        Platform.runLater(() -> requestFocus());
    }

    @Override
    public void onOpponentProgress(double wpm, double accuracy) {
        oppWpmLabel.setText(String.format("%.0f WPM", wpm));
        oppAccLabel.setText(String.format("%.1f%% Acc", accuracy));

        // Update opponent progress bar based on estimated chars done vs total
        if (session != null && paragraphText.length() > 0) {
            double estimatedChars = (wpm / 60.0) * 5.0 * Math.max(1.0, raceElapsedSeconds);
            double prog = Math.min(1.0, Math.max(0, estimatedChars / paragraphText.length()));
            oppProgressBar.setProgress(prog);
        }
    }

    @Override
    public void onOpponentFinished(double wpm, double accuracy, int errors, double time) {
        oppWpmLabel.setText(String.format("%.0f WPM", wpm));
        oppAccLabel.setText(String.format("%.1f%% Acc", accuracy));
        oppStatusLabel.setText("✅ Finished!");
        oppProgressBar.setProgress(1.0);
    }

    @Override
    public void onTimeTick(int secondsRemaining, double elapsed) {
        this.raceElapsedSeconds = elapsed;
        timerLabel.setText(secondsRemaining + "s");
        // Update my progress bar based on cursor position
        if (session != null && paragraphText.length() > 0) {
            double prog = (double) session.getCursorIndex() / paragraphText.length();
            myProgressBar.setProgress(Math.min(1.0, prog));
        }
    }

    @Override
    public void onStatsUpdated(double grossWpm, double netWpm, double accuracy, int mistakes) {
        myWpmLabel.setText(String.format("%.0f WPM", netWpm));
        myAccLabel.setText(String.format("%.1f%% Acc", accuracy));
        myMistakesLabel.setText(mistakes + " Err");
    }

    @Override
    public void onCharProcessed(int index, boolean correct) {
        if (textNodes == null || index < 0 || index >= textNodes.length) return;

        // Color typed characters
        for (int i = 0; i <= index && i < textNodes.length; i++) {
            if (session != null && i < session.getCharCorrect().length) {
                boolean wasCorrect = session.getCharCorrect()[i];
                textNodes[i].setFill(wasCorrect ? Color.web("#4ade80") : Color.web("#f87171"));
                textNodes[i].setStyle("-fx-font-weight: normal;");
            }
        }

        // Highlight cursor position (next char to type)
        int next = index + 1;
        if (next < textNodes.length) {
            // Reset previous cursor
            if (lastRenderedIdx >= 0 && lastRenderedIdx < textNodes.length) {
                // already handled above
            }
            textNodes[next].setFill(Color.web("#22d3ee"));
            textNodes[next].setStyle("-fx-underline: true;");
        }
        lastRenderedIdx = next;

        // Update keyboard highlight
        if (index >= 0 && index < paragraphText.length()) {
            char c = paragraphText.charAt(index);
            keyboard.flashKey(c, correct);
        }
    }

    @Override
    public void onResult(String winner, double myWpm, double myAcc, double oppWpm, double oppAcc) {
        boolean iWon = winner.equalsIgnoreCase(nameField.getText().trim()) ||
                       winner.equalsIgnoreCase("You") ||
                       winner.equalsIgnoreCase(nameField.getText().trim() + " wins");

        winnerLabel.setText("🏆 Winner: " + winner);
        myResultLabel.setText(String.format("You:      %5.1f WPM | %5.1f%% Accuracy", myWpm, myAcc));
        oppResultLabel.setText(String.format("Opponent: %5.1f WPM | %5.1f%% Accuracy", oppWpm, oppAcc));

        showScreen(Screen.RESULT);
    }

    @Override
    public void onOpponentLeft() {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Opponent Left");
            alert.setHeaderText("Opponent Disconnected");
            alert.setContentText("Your opponent left the game. The race has ended.");
            alert.showAndWait();
            resetToLobby();
        });
    }

    @Override
    public void onError(String msg) {
        Platform.runLater(() -> {
            lobbyLog.appendText("⚠ " + msg + "\n");
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Network Error");
            alert.setHeaderText("Multiplayer Error");
            alert.setContentText(msg);
            alert.showAndWait();
        });
    }

    @Override
    public void onLog(String msg) {
        // Log goes to lobby log if visible, or ignore during race
        Platform.runLater(() -> {
            if (lobbyPane.isVisible() || waitingPane.isVisible()) {
                lobbyLog.appendText(msg + "\n");
            }
        });
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  KEYBOARD INPUT HANDLING
    // ══════════════════════════════════════════════════════════════════════════
    private void handleKeyTyped(KeyEvent e) {
        if (session == null || session.getState() != MultiplayerSession.State.RACING) return;
        if (racePane == null || !racePane.isVisible()) return;

        String ch = e.getCharacter();
        if (ch.isEmpty() || ch.charAt(0) < 32) return; // skip control chars except handled below
        session.processCharacter(ch.charAt(0));
    }

    private void handleKeyPressed(KeyEvent e) {
        if (session == null || session.getState() != MultiplayerSession.State.RACING) return;
        if (racePane == null || !racePane.isVisible()) return;

        if (e.getCode() == KeyCode.BACK_SPACE) {
            session.undoLastChar();
            // Re-render cursor area
            int idx = session.getCursorIndex();
            if (idx >= 0 && idx < textNodes.length) {
                textNodes[idx].setFill(Color.web("#22d3ee"));
                textNodes[idx].setStyle("-fx-underline: true;");
            }
            if (idx + 1 < textNodes.length) {
                // reset next char
                textNodes[idx + 1].setFill(Color.web("#94a3b8"));
                textNodes[idx + 1].setStyle("");
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  TEXT FLOW BUILDER
    // ══════════════════════════════════════════════════════════════════════════
    private void buildTextFlow(String text) {
        textFlow.getChildren().clear();
        textNodes = new Text[text.length()];
        for (int i = 0; i < text.length(); i++) {
            Text t = new Text(String.valueOf(text.charAt(i)));
            t.setFont(Font.font("Monospace", 17));
            t.setFill(Color.web("#94a3b8")); // default: untyped
            textNodes[i] = t;
            textFlow.getChildren().add(t);
        }
        // Highlight first char as cursor
        if (textNodes.length > 0) {
            textNodes[0].setFill(Color.web("#22d3ee"));
            textNodes[0].setStyle("-fx-underline: true;");
        }
        lastRenderedIdx = 0;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  SCREEN SWITCHING
    // ══════════════════════════════════════════════════════════════════════════
    private void showScreen(Screen s) {
        lobbyPane.setVisible(s == Screen.LOBBY);
        waitingPane.setVisible(s == Screen.WAITING);
        racePane.setVisible(s == Screen.RACE);
        resultPane.setVisible(s == Screen.RESULT);

        if (s == Screen.RACE) {
            // Bring race pane to front
            racePane.toFront();
            countdownOverlay.toFront();
        } else if (s == Screen.WAITING) {
            waitingPane.toFront();
        }
    }

    /** Called when application window closes so sockets and threads shut down cleanly. */
    public void cleanup() {
        if (client != null) {
            try { client.disconnect(); } catch (Exception ignored) {}
            client = null;
        }
        if (server != null) {
            server.shutdown();
            server = null;
        }
    }

    private void resetToLobby() {
        // Clean up old client/session/server
        if (client != null) {
            try { client.disconnect(); } catch (Exception ignored) {}
            client = null;
        }
        if (server != null) {
            server.shutdown();
            server = null;
        }
        session = null;

        roomCodeLabel.setText("—");
        codeInputField.clear();
        joinStatusLabel.setText("");
        lobbyLog.setText("— Multiplayer ready. Create or join a room. —\n");
        createBtn.setDisable(false);
        joinBtn.setDisable(false);
        countdownOverlay.setVisible(false);

        showScreen(Screen.LOBBY);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  HELPERS
    // ══════════════════════════════════════════════════════════════════════════
    private double getElapsedGuess() {
        // Rough estimate of elapsed time for opponent progress bar
        return 0;
    }

    private VBox buildStatCard(String id, String title) {
        // Placeholder – real cards built in buildRaceHUDCard
        return new VBox();
    }

    private Label findLabel(VBox card, String keyword) {
        // Placeholder helper (not actually used after refactor)
        return new Label();
    }
}
