package com.typingmaster.ui;

import com.typingmaster.model.KeyStat;
import com.typingmaster.model.PlayerScore;
import com.typingmaster.model.TestResult;
import com.typingmaster.service.LeaderboardManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.function.Consumer;

/**
 * Authentic Typing Master Style Test Result Certificate Dialog.
 */
public class ResultDialog extends Stage {

    public ResultDialog(Stage owner, TestResult result, LeaderboardManager leaderboardManager,
                        Runnable onTryAgain, Runnable onNextChallenge) {
        initOwner(owner);
        initModality(Modality.APPLICATION_MODAL);
        setTitle("Typing Master - Test Completed");
        setResizable(false);

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("result-dialog-root");
        root.setPrefWidth(520);

        // Header
        Label headerTitle = new Label("🏆 TEST RESULT CERTIFICATE");
        headerTitle.getStyleClass().add("result-header-title");

        Label challengeName = new Label(result.getChallengeTitle());
        challengeName.getStyleClass().add("result-challenge-title");

        // Rating Badge
        Label ratingBadge = new Label(result.getPerformanceRating().toUpperCase());
        ratingBadge.getStyleClass().addAll("result-rating-badge", "badge-primary");

        // Big Metric Badges
        HBox bigCards = new HBox(16);
        bigCards.setAlignment(Pos.CENTER);

        VBox netWpmCard = createMetricCard("NET SPEED", String.format("%.0f", result.getNetWpm()), "WPM", "#10b981");
        VBox accuracyCard = createMetricCard("ACCURACY", String.format("%.1f", result.getAccuracy()), "%", "#00d2d3");
        VBox grossWpmCard = createMetricCard("GROSS SPEED", String.format("%.0f", result.getGrossWpm()), "WPM", "#3b82f6");

        bigCards.getChildren().addAll(netWpmCard, accuracyCard, grossWpmCard);

        // Detailed Stats Grid
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(8);
        grid.setAlignment(Pos.CENTER);
        grid.setPadding(new Insets(8, 0, 8, 0));

        addGridRow(grid, 0, "Test Duration:", String.format("%.1f seconds", result.getTimeElapsedSeconds()));
        addGridRow(grid, 1, "Total Keystrokes:", String.valueOf(result.getTotalKeystrokes()));
        addGridRow(grid, 2, "Correct Keystrokes:", String.valueOf(result.getCorrectKeystrokes()));
        addGridRow(grid, 3, "Mistakes / Errors:", String.valueOf(result.getErrorKeystrokes()));

        // Problem Keys from HashMap
        VBox problemKeysBox = new VBox(6);
        problemKeysBox.setAlignment(Pos.CENTER_LEFT);
        Label pkLabel = new Label("Difficult Keys (Identified by HashMap):");
        pkLabel.getStyleClass().add("result-section-label");

        HBox keysRow = new HBox(8);
        keysRow.setAlignment(Pos.CENTER_LEFT);

        if (result.getProblemKeys().isEmpty()) {
            Label noErr = new Label("None! Flawless typing accuracy.");
            noErr.setStyle("-fx-text-fill: #10b981; -fx-font-style: italic;");
            keysRow.getChildren().add(noErr);
        } else {
            for (KeyStat ks : result.getProblemKeys()) {
                Label pill = new Label(String.format("'%s' (%d err)", ks.getDisplayChar(), ks.getMistakes()));
                pill.getStyleClass().add("problem-key-pill");
                keysRow.getChildren().add(pill);
            }
        }
        problemKeysBox.getChildren().addAll(pkLabel, keysRow);

        Separator sep = new Separator();

        // Save to Leaderboard Form
        VBox saveBox = new VBox(8);
        Label saveLabel = new Label("Save Result to Top Players Leaderboard:");
        saveLabel.getStyleClass().add("result-section-label");

        HBox inputRow = new HBox(10);
        inputRow.setAlignment(Pos.CENTER);

        TextField nameField = new TextField("Speedster");
        nameField.setPromptText("Enter your player name");
        HBox.setHgrow(nameField, Priority.ALWAYS);
        nameField.getStyleClass().add("result-name-field");

        Button saveBtn = new Button("💾 Save Score");
        saveBtn.getStyleClass().addAll("btn-action", "btn-save");

        Label saveMsg = new Label("");
        saveMsg.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold;");

        saveBtn.setOnAction(e -> {
            String name = nameField.getText().trim();
            if (name.isEmpty()) name = "Anonymous";
            PlayerScore score = new PlayerScore(
                name, result.getNetWpm(), result.getGrossWpm(), result.getAccuracy(),
                result.getErrorKeystrokes(), (int) result.getTimeElapsedSeconds(), result.getChallengeTitle()
            );
            leaderboardManager.addScore(score);
            saveBtn.setDisable(true);
            nameField.setDisable(true);
            saveMsg.setText("✓ Saved to Leaderboard! Ranked in Top Players.");
        });

        inputRow.getChildren().addAll(nameField, saveBtn);
        saveBox.getChildren().addAll(saveLabel, inputRow, saveMsg);

        // Action Buttons Row
        HBox btnRow = new HBox(12);
        btnRow.setAlignment(Pos.CENTER);

        Button tryAgainBtn = new Button("↺ Try Again");
        tryAgainBtn.getStyleClass().add("btn-secondary");
        tryAgainBtn.setOnAction(e -> {
            close();
            if (onTryAgain != null) onTryAgain.run();
        });

        Button nextChallengeBtn = new Button("Next Challenge in Queue ⏭");
        nextChallengeBtn.getStyleClass().addAll("btn-action", "btn-primary");
        nextChallengeBtn.setOnAction(e -> {
            close();
            if (onNextChallenge != null) onNextChallenge.run();
        });

        btnRow.getChildren().addAll(tryAgainBtn, nextChallengeBtn);

        root.getChildren().addAll(headerTitle, challengeName, ratingBadge, bigCards, grid, problemKeysBox, sep, saveBox, btnRow);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/styles/typingmaster.css").toExternalForm());
        setScene(scene);
    }

    private VBox createMetricCard(String title, String val, String unit, String color) {
        VBox card = new VBox(4);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(12, 18, 12, 18));
        card.getStyleClass().add("result-metric-card");
        card.setStyle("-fx-border-color: " + color + ";");

        Label t = new Label(title);
        t.getStyleClass().add("result-card-title");

        HBox valBox = new HBox(4);
        valBox.setAlignment(Pos.BASELINE_CENTER);
        Label v = new Label(val);
        v.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
        Label u = new Label(unit);
        u.setStyle("-fx-font-size: 14px; -fx-text-fill: #94a3b8;");
        valBox.getChildren().addAll(v, u);

        card.getChildren().addAll(t, valBox);
        return card;
    }

    private void addGridRow(GridPane grid, int row, String label, String value) {
        Label l = new Label(label);
        l.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");
        Label v = new Label(value);
        v.setStyle("-fx-text-fill: #f1f5f9; -fx-font-size: 13px; -fx-font-weight: bold;");
        grid.add(l, 0, row);
        grid.add(v, 1, row);
    }
}

