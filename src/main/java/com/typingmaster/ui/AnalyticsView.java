package com.typingmaster.ui;

import com.typingmaster.dsa.MistakeHashMap;
import com.typingmaster.model.KeyStat;
import com.typingmaster.service.TypingEngine;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.Collections;
import java.util.List;

/**
 * Analytics View:
 * Explicitly visualizes the MistakeHashMap tracking character frequency,
 * keystroke attempts, and typing mistakes.
 */
public class AnalyticsView extends VBox {

    private final TypingEngine engine;
    private TableView<KeyStat> statsTable;
    private HBox problemKeysContainer;
    private Label totalMistakesLabel;
    private Label totalAttemptsLabel;
    private Label avgAccuracyLabel;

    public AnalyticsView(TypingEngine engine) {
        this.engine = engine;

        setSpacing(16);
        setPadding(new Insets(24));
        getStyleClass().add("analytics-view-root");

        buildHeader();
        buildSummaryCards();
        buildProblemKeysSection();
        buildCharacterTable();

        refreshAnalytics();
    }

    private void buildHeader() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(2);
        Label title = new Label("📊 MISTAKE & FREQUENCY ANALYTICS (HASHMAP)");
        title.getStyleClass().add("view-header-title");

        Label subtitle = new Label("Real-time character tracking powered by MistakeHashMap (separate chaining collision resolution).");
        subtitle.getStyleClass().add("view-header-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = new Button("🔄 Refresh Data");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> refreshAnalytics());

        header.getChildren().addAll(titleBox, spacer, refreshBtn);
        getChildren().add(header);
    }

    private void buildSummaryCards() {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER);

        VBox attCard = createCard("TOTAL KEYSTROKES TRACKED", totalAttemptsLabel = new Label("0"), "#3b82f6");
        VBox errCard = createCard("TOTAL MISTAKES LOGGED", totalMistakesLabel = new Label("0"), "#ef4444");
        VBox accCard = createCard("AGGREGATE ACCURACY", avgAccuracyLabel = new Label("100%"), "#10b981");

        HBox.setHgrow(attCard, Priority.ALWAYS);
        HBox.setHgrow(errCard, Priority.ALWAYS);
        HBox.setHgrow(accCard, Priority.ALWAYS);

        row.getChildren().addAll(attCard, errCard, accCard);
        getChildren().add(row);
    }

    private VBox createCard(String title, Label valLabel, String color) {
        VBox card = new VBox(4);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.getStyleClass().add("hud-card");

        Label t = new Label(title);
        t.getStyleClass().add("hud-title");

        valLabel.getStyleClass().add("hud-value");
        valLabel.setStyle("-fx-text-fill: " + color + ";");

        card.getChildren().addAll(t, valLabel);
        return card;
    }

    private void buildProblemKeysSection() {
        VBox section = new VBox(8);
        section.setPadding(new Insets(16));
        section.getStyleClass().add("problem-keys-box");

        Label title = new Label("🎯 Problem Keys (Identified by HashMap):");
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #f59e0b;");

        problemKeysContainer = new HBox(10);
        problemKeysContainer.setAlignment(Pos.CENTER_LEFT);

        section.getChildren().addAll(title, problemKeysContainer);
        getChildren().add(section);
    }

    private void buildCharacterTable() {
        VBox tableBox = new VBox(8);
        VBox.setVgrow(tableBox, Priority.ALWAYS);

        Label title = new Label("Complete Character Frequency Table (HashMap Buckets):");
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #cbd5e1;");

        statsTable = new TableView<>();
        statsTable.getStyleClass().add("dsa-table");
        statsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<KeyStat, String> charCol = new TableColumn<>("Key Character");
        charCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDisplayChar()));

        TableColumn<KeyStat, String> codeCol = new TableColumn<>("ASCII Code");
        codeCol.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf((int) data.getValue().getCharacter())));

        TableColumn<KeyStat, String> attemptsCol = new TableColumn<>("Total Typed");
        attemptsCol.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getTotalAttempts())));

        TableColumn<KeyStat, String> correctCol = new TableColumn<>("Correct");
        correctCol.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getCorrect())));

        TableColumn<KeyStat, String> mistakeCol = new TableColumn<>("Mistakes");
        mistakeCol.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getMistakes())));

        TableColumn<KeyStat, String> errRateCol = new TableColumn<>("Error Rate %");
        errRateCol.setCellValueFactory(data -> new SimpleStringProperty(String.format("%.1f%%", data.getValue().getErrorRate())));

        TableColumn<KeyStat, String> accCol = new TableColumn<>("Accuracy %");
        accCol.setCellValueFactory(data -> new SimpleStringProperty(String.format("%.1f%%", data.getValue().getAccuracy())));

        statsTable.getColumns().addAll(charCol, codeCol, attemptsCol, correctCol, mistakeCol, errRateCol, accCol);
        tableBox.getChildren().addAll(title, statsTable);
        getChildren().add(tableBox);
    }

    public void refreshAnalytics() {
        MistakeHashMap<Character, KeyStat> map = engine.getMistakeMap();
        List<KeyStat> list = map.values();
        Collections.sort(list); // Sort by highest error rate first

        statsTable.getItems().setAll(list);

        int totalAttempts = 0;
        int totalMistakes = 0;
        for (KeyStat ks : list) {
            totalAttempts += ks.getTotalAttempts();
            totalMistakes += ks.getMistakes();
        }

        totalAttemptsLabel.setText(String.valueOf(totalAttempts));
        totalMistakesLabel.setText(String.valueOf(totalMistakes));

        double acc = totalAttempts > 0 ? ((totalAttempts - totalMistakes) * 100.0 / totalAttempts) : 100.0;
        avgAccuracyLabel.setText(String.format("%.1f%%", acc));

        // Update Problem Keys
        problemKeysContainer.getChildren().clear();
        List<KeyStat> topProblems = map.getTopProblemKeys(6);
        if (topProblems.isEmpty()) {
            Label noErr = new Label("✨ No problem keys detected yet! Continue typing to collect stats.");
            noErr.setStyle("-fx-text-fill: #94a3b8; -fx-font-style: italic;");
            problemKeysContainer.getChildren().add(noErr);
        } else {
            for (KeyStat ks : topProblems) {
                VBox card = new VBox(2);
                card.setAlignment(Pos.CENTER);
                card.setPadding(new Insets(8, 12, 8, 12));
                card.getStyleClass().add("problem-key-card");

                Label keyLbl = new Label("'" + ks.getDisplayChar() + "'");
                keyLbl.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #ef4444;");

                Label rateLbl = new Label(String.format("%.1f%% err", ks.getErrorRate()));
                rateLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #fca5a5;");

                card.getChildren().addAll(keyLbl, rateLbl);
                problemKeysContainer.getChildren().add(card);
            }
        }
    }
}

