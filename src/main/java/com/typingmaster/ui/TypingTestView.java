package com.typingmaster.ui;

import com.typingmaster.dsa.CustomArray;
import com.typingmaster.dsa.StringMatcher;
import com.typingmaster.model.TestResult;
import com.typingmaster.model.TypingChallenge;
import com.typingmaster.service.ChallengeManager;
import com.typingmaster.service.LeaderboardManager;
import com.typingmaster.service.SoundService;
import com.typingmaster.service.TypingEngine;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;

import java.util.List;

/**
 * Main Typing Master Challenge View:
 * Features live paragraph rendering, real-time WPM & Accuracy meters,
 * 60-second countdown timer, Trie word autocomplete pills, Stack-powered Undo,
 * and Virtual Keyboard guide.
 */
public class TypingTestView extends VBox implements TypingEngine.EngineListener {

    private final TypingEngine engine;
    private final ChallengeManager challengeManager;
    private final LeaderboardManager leaderboardManager;

    // UI Elements - Top bar
    private Label challengeTitleLabel;
    private Label categoryBadge;
    private Label difficultyBadge;
    private ComboBox<Integer> durationCombo;
    private Button soundToggleBtn;

    // UI Elements - Live HUD
    private Label timerLabel;
    private ProgressBar timerBar;
    private Label netWpmLabel;
    private Label grossWpmLabel;
    private Label accuracyLabel;
    private Label mistakesLabel;
    private Label undoStackLabel;

    // UI Elements - Typing text area
    private TextFlow textFlow;
    private ScrollPane textScrollPane;
    private Text[] charTexts;

    // UI Elements - Autocomplete bar
    private HBox autocompleteBar;
    private Label autocompletePrefixLabel;

    // Virtual Keyboard
    private VirtualKeyboardView keyboardView;

    // Action buttons
    private Button undoBtn;
    private Button undoWordBtn;
    private Button nextChallengeBtn;
    private Button restartBtn;

    public TypingTestView(TypingEngine engine, ChallengeManager challengeManager, LeaderboardManager leaderboardManager) {
        this.engine = engine;
        this.challengeManager = challengeManager;
        this.leaderboardManager = leaderboardManager;

        engine.setListener(this);

        setSpacing(14);
        setPadding(new Insets(16, 24, 16, 24));
        getStyleClass().add("typing-test-root");

        buildHeader();
        buildHudMeters();
        buildParagraphArea();
        buildAutocompleteBar();
        buildControlsRow();
        buildKeyboardArea();

        // Keyboard Event Handling for Typing
        setFocusTraversable(true);
        setOnKeyPressed(this::handleKeyPressed);

        // Load current challenge from queue
        loadActiveChallenge();
    }

    private void buildHeader() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("test-header-bar");

        VBox titleBox = new VBox(2);
        challengeTitleLabel = new Label("Typing Challenge");
        challengeTitleLabel.getStyleClass().add("challenge-title-text");

        HBox metaRow = new HBox(8);
        metaRow.setAlignment(Pos.CENTER_LEFT);
        categoryBadge = new Label("Computer Science");
        categoryBadge.getStyleClass().addAll("badge-pill", "badge-info");
        difficultyBadge = new Label("Medium");
        difficultyBadge.getStyleClass().addAll("badge-pill", "badge-warning");
        metaRow.getChildren().addAll(categoryBadge, difficultyBadge);
        titleBox.getChildren().addAll(challengeTitleLabel, metaRow);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Time selector
        Label timeSelectLabel = new Label("Test Duration:");
        timeSelectLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");
        durationCombo = new ComboBox<>();
        durationCombo.getItems().addAll(30, 60, 120, 0); // 0 = free play
        durationCombo.setValue(60); // Default 60s as per requirement!
        durationCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Integer val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) setText("");
                else setText(val == 0 ? "Free Play" : val + " Seconds");
            }
        });
        durationCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Integer val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) setText("");
                else setText(val == 0 ? "Free Play" : val + " Seconds");
            }
        });
        durationCombo.setOnAction(e -> {
            Integer selected = durationCombo.getValue();
            if (selected != null) {
                engine.setDurationSeconds(selected);
                restartCurrentChallenge();
            }
        });

        // Sound Toggle
        soundToggleBtn = new Button("🔊 Sound: ON");
        soundToggleBtn.getStyleClass().add("btn-secondary");
        soundToggleBtn.setOnAction(e -> {
            boolean next = !SoundService.isSoundEnabled();
            SoundService.setSoundEnabled(next);
            soundToggleBtn.setText(next ? "🔊 Sound: ON" : "🔇 Sound: OFF");
            requestFocus();
        });

        header.getChildren().addAll(titleBox, spacer, timeSelectLabel, durationCombo, soundToggleBtn);
        getChildren().add(header);
    }

    private void buildHudMeters() {
        HBox hud = new HBox(12);
        hud.setAlignment(Pos.CENTER);
        hud.getStyleClass().add("hud-container");

        // 1. Timer Card
        VBox timerCard = new VBox(2);
        timerCard.setAlignment(Pos.CENTER);
        timerCard.setPadding(new Insets(8, 16, 8, 16));
        timerCard.getStyleClass().add("hud-card");
        HBox.setHgrow(timerCard, Priority.ALWAYS);

        Label timerTitle = new Label("⏱ TIME REMAINING");
        timerTitle.getStyleClass().add("hud-title");
        timerLabel = new Label("60s");
        timerLabel.getStyleClass().addAll("hud-value", "hud-timer-val");
        timerBar = new ProgressBar(1.0);
        timerBar.setPrefWidth(120);
        timerBar.getStyleClass().add("hud-timer-bar");
        timerCard.getChildren().addAll(timerTitle, timerLabel, timerBar);

        // 2. Net WPM Card
        VBox netWpmCard = createHudCard("🚀 NET SPEED", netWpmLabel = new Label("0"), "WPM", "#10b981");
        HBox.setHgrow(netWpmCard, Priority.ALWAYS);

        // 3. Gross WPM Card
        VBox grossWpmCard = createHudCard("📊 GROSS SPEED", grossWpmLabel = new Label("0"), "WPM", "#3b82f6");
        HBox.setHgrow(grossWpmCard, Priority.ALWAYS);

        // 4. Accuracy Card
        VBox accCard = createHudCard("🎯 ACCURACY", accuracyLabel = new Label("100%"), "", "#00d2d3");
        HBox.setHgrow(accCard, Priority.ALWAYS);

        // 5. Mistakes Card
        VBox errCard = createHudCard("❌ MISTAKES", mistakesLabel = new Label("0"), "errors", "#ef4444");
        HBox.setHgrow(errCard, Priority.ALWAYS);

        // 6. Undo Stack Card
        VBox undoCard = createHudCard("↺ STACK DEPTH", undoStackLabel = new Label("0"), "actions", "#a855f7");
        HBox.setHgrow(undoCard, Priority.ALWAYS);

        hud.getChildren().addAll(timerCard, netWpmCard, grossWpmCard, accCard, errCard, undoCard);
        getChildren().add(hud);
    }

    private VBox createHudCard(String title, Label valLabel, String unit, String colorHex) {
        VBox card = new VBox(2);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(8, 14, 8, 14));
        card.getStyleClass().add("hud-card");

        Label t = new Label(title);
        t.getStyleClass().add("hud-title");

        HBox valBox = new HBox(4);
        valBox.setAlignment(Pos.BASELINE_CENTER);
        valLabel.getStyleClass().add("hud-value");
        valLabel.setStyle("-fx-text-fill: " + colorHex + ";");

        Label u = new Label(unit);
        u.getStyleClass().add("hud-unit");
        valBox.getChildren().addAll(valLabel, u);

        card.getChildren().addAll(t, valBox);
        return card;
    }

    private void buildParagraphArea() {
        VBox textContainer = new VBox(6);
        textContainer.getStyleClass().add("paragraph-viewport-container");

        Label hintLabel = new Label("💡 Start typing below. The 60-second timer begins automatically on your first keypress!");
        hintLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px; -fx-font-style: italic;");

        textFlow = new TextFlow();
        textFlow.setLineSpacing(8);
        textFlow.setPadding(new Insets(16));
        textFlow.getStyleClass().add("typing-text-flow");

        textScrollPane = new ScrollPane(textFlow);
        textScrollPane.setFitToWidth(true);
        textScrollPane.setPrefHeight(135);
        textScrollPane.setMaxHeight(150);
        textScrollPane.getStyleClass().add("typing-scroll-pane");

        textContainer.getChildren().addAll(hintLabel, textScrollPane);
        getChildren().add(textContainer);
    }

    private void buildAutocompleteBar() {
        autocompleteBar = new HBox(10);
        autocompleteBar.setAlignment(Pos.CENTER_LEFT);
        autocompleteBar.setPadding(new Insets(6, 12, 6, 12));
        autocompleteBar.getStyleClass().add("autocomplete-bar");

        Label trieIcon = new Label("⚡ Trie Autocomplete:");
        trieIcon.setStyle("-fx-text-fill: #00d2d3; -fx-font-weight: bold; -fx-font-size: 12px;");

        autocompletePrefixLabel = new Label("(type to see prefix suggestions)");
        autocompletePrefixLabel.setStyle("-fx-text-fill: #64748b; -fx-font-style: italic; -fx-font-size: 12px;");

        autocompleteBar.getChildren().addAll(trieIcon, autocompletePrefixLabel);
        getChildren().add(autocompleteBar);
    }

    private void buildControlsRow() {
        HBox controls = new HBox(12);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(4, 0, 4, 0));

        undoBtn = new Button("↶ Undo Keystroke (Ctrl+Z)");
        undoBtn.getStyleClass().addAll("btn-control", "btn-undo");
        undoBtn.setOnAction(e -> {
            engine.undoLastAction();
            requestFocus();
        });

        undoWordBtn = new Button("↶↶ Undo Word (Ctrl+Back)");
        undoWordBtn.getStyleClass().addAll("btn-control", "btn-undo-word");
        undoWordBtn.setOnAction(e -> {
            engine.undoLastWord();
            requestFocus();
        });

        restartBtn = new Button("↺ Restart Test");
        restartBtn.getStyleClass().add("btn-secondary");
        restartBtn.setOnAction(e -> {
            restartCurrentChallenge();
            requestFocus();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        nextChallengeBtn = new Button("Next Challenge in Queue ⏭");
        nextChallengeBtn.getStyleClass().addAll("btn-action", "btn-next-queue");
        nextChallengeBtn.setOnAction(e -> {
            advanceToNextInQueue();
            requestFocus();
        });

        controls.getChildren().addAll(undoBtn, undoWordBtn, restartBtn, spacer, nextChallengeBtn);
        getChildren().add(controls);
    }

    private void buildKeyboardArea() {
        keyboardView = new VirtualKeyboardView();
        getChildren().add(keyboardView);
    }

    private void handleKeyPressed(KeyEvent event) {
        if (engine.isFinished()) return;

        // Undo on Ctrl+Z
        if (event.isControlDown() && event.getCode() == KeyCode.Z) {
            engine.undoLastAction();
            event.consume();
            return;
        }

        // Backspace
        if (event.getCode() == KeyCode.BACK_SPACE) {
            if (event.isControlDown()) {
                engine.undoLastWord();
            } else {
                engine.undoLastAction();
            }
            event.consume();
            return;
        }

        // Tab or Numbers for Autocomplete
        if (event.getCode() == KeyCode.TAB) {
            event.consume();
            List<String> suggestions = engine.getAutocompleteTrie().getWordsWithPrefix(getCurrentWordPrefix(), 1);
            if (!suggestions.isEmpty()) {
                engine.applyAutocomplete(suggestions.get(0));
            }
            return;
        }

        // Normal typed characters
        String text = event.getText();
        if (text != null && text.length() == 1) {
            char typed = text.charAt(0);
            if (typed >= 32 && typed <= 126 || typed == '\n' || typed == '\t') {
                engine.processCharacter(typed);
                event.consume();
            }
        }
    }

    private String getCurrentWordPrefix() {
        CustomArray<Character> target = engine.getTargetChars();
        int cursor = engine.getCursorIndex();
        if (target == null || cursor <= 0) return "";
        StringBuilder sb = new StringBuilder();
        int i = cursor - 1;
        while (i >= 0 && target.get(i) != ' ') {
            sb.insert(0, target.get(i));
            i--;
        }
        return sb.toString();
    }

    public void loadActiveChallenge() {
        TypingChallenge challenge = challengeManager.getCurrentChallenge();
        if (challenge != null) {
            challengeTitleLabel.setText(challenge.getTitle());
            categoryBadge.setText(challenge.getCategory());
            difficultyBadge.setText(challenge.getDifficulty());
            engine.loadChallenge(challenge);
            renderParagraphText();
            keyboardView.highlightNextKey(engine.getNextExpectedChar());
        }
        Platform.runLater(this::requestFocus);
    }

    public void restartCurrentChallenge() {
        engine.loadChallenge(challengeManager.getCurrentChallenge());
        renderParagraphText();
        keyboardView.highlightNextKey(engine.getNextExpectedChar());
        Platform.runLater(this::requestFocus);
    }

    public void advanceToNextInQueue() {
        challengeManager.advanceToNextChallenge();
        loadActiveChallenge();
    }

    private void renderParagraphText() {
        textFlow.getChildren().clear();
        CustomArray<Character> chars = engine.getTargetChars();
        if (chars == null) return;

        charTexts = new Text[chars.size()];
        for (int i = 0; i < chars.size(); i++) {
            char c = chars.get(i);
            Text t = new Text(String.valueOf(c));
            t.getStyleClass().add("char-pending");
            if (i == 0) {
                t.getStyleClass().add("char-cursor");
            }
            charTexts[i] = t;
            textFlow.getChildren().add(t);
        }
    }

    // EngineListener Implementations
    @Override
    public void onKeystrokeProcessed(int cursorIndex, boolean correct, char typedChar, char expectedChar) {
        Platform.runLater(() -> {
            if (charTexts != null && cursorIndex < charTexts.length) {
                Text t = charTexts[cursorIndex];
                t.getStyleClass().removeAll("char-pending", "char-cursor", "char-correct", "char-incorrect");
                if (correct) {
                    t.getStyleClass().add("char-correct");
                } else {
                    t.getStyleClass().add("char-incorrect");
                }
            }

            // Move cursor to next char
            int nextCursor = engine.getCursorIndex();
            if (charTexts != null && nextCursor < charTexts.length) {
                charTexts[nextCursor].getStyleClass().add("char-cursor");
            }

            // Keyboard visual feedback
            keyboardView.flashKey(typedChar, correct);
            keyboardView.highlightNextKey(engine.getNextExpectedChar());

            // Auto-scroll paragraph viewport if cursor moves forward
            if (charTexts != null && nextCursor < charTexts.length) {
                double scrollVal = (double) nextCursor / charTexts.length;
                textScrollPane.setVvalue(Math.max(0.0, scrollVal - 0.2));
            }
        });
    }

    @Override
    public void onStatsUpdated(double grossWpm, double netWpm, double accuracy, int mistakes, int stackSize) {
        Platform.runLater(() -> {
            netWpmLabel.setText(String.format("%.0f", netWpm));
            grossWpmLabel.setText(String.format("%.0f", grossWpm));
            accuracyLabel.setText(String.format("%.1f%%", accuracy));
            mistakesLabel.setText(String.valueOf(mistakes));
            undoStackLabel.setText(String.valueOf(stackSize));
        });
    }

    @Override
    public void onTimeTick(int secondsRemaining, double secondsElapsed) {
        Platform.runLater(() -> {
            int duration = engine.getDurationSeconds();
            if (duration > 0) {
                timerLabel.setText(secondsRemaining + "s");
                double progress = (double) secondsRemaining / duration;
                timerBar.setProgress(progress);
                if (secondsRemaining <= 10) {
                    timerLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold;");
                } else {
                    timerLabel.setStyle("");
                }
            } else {
                timerLabel.setText(String.format("%.0fs", secondsElapsed));
                timerBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
            }
        });
    }

    @Override
    public void onAutocompleteUpdated(List<String> suggestions, String currentPrefix) {
        Platform.runLater(() -> {
            autocompleteBar.getChildren().clear();

            Label trieIcon = new Label("⚡ Trie Autocomplete:");
            trieIcon.setStyle("-fx-text-fill: #00d2d3; -fx-font-weight: bold; -fx-font-size: 12px;");
            autocompleteBar.getChildren().add(trieIcon);

            if (suggestions.isEmpty()) {
                if (currentPrefix.isEmpty()) {
                    autocompletePrefixLabel.setText("(type to see prefix suggestions)");
                } else {
                    autocompletePrefixLabel.setText("No completion for \"" + currentPrefix + "\"");
                }
                autocompleteBar.getChildren().add(autocompletePrefixLabel);
            } else {
                for (int i = 0; i < suggestions.size(); i++) {
                    String suggestion = suggestions.get(i);
                    String keyHint = (i == 0) ? "[Tab]" : "[" + (i + 1) + "]";
                    Button pill = new Button(keyHint + " " + suggestion);
                    pill.getStyleClass().add("autocomplete-pill");
                    pill.setOnAction(e -> {
                        engine.applyAutocomplete(suggestion);
                        requestFocus();
                    });
                    autocompleteBar.getChildren().add(pill);
                }
            }
        });
    }

    @Override
    public void onTestCompleted(TestResult result) {
        Stage stage = (Stage) getScene().getWindow();
        ResultDialog dialog = new ResultDialog(
            stage, result, leaderboardManager,
            this::restartCurrentChallenge,
            this::advanceToNextInQueue
        );
        dialog.show();
    }
}

