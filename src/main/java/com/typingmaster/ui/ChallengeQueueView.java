package com.typingmaster.ui;

import com.typingmaster.model.TypingChallenge;
import com.typingmaster.service.ChallengeManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

/**
 * Challenge Queue View:
 * Explicitly visualizes the FIFO Queue DSA managing the sequence of typing challenges.
 * Allows inspecting upcoming challenges, enqueueing custom paragraphs,
 * and dequeuing the next challenge.
 */
public class ChallengeQueueView extends VBox {

    private final ChallengeManager challengeManager;
    private final Runnable onActiveChallengeChanged;

    private Label activeChallengeLabel;
    private TableView<TypingChallenge> queueTable;
    private Label queueSizeBadge;

    public ChallengeQueueView(ChallengeManager challengeManager, Runnable onActiveChallengeChanged) {
        this.challengeManager = challengeManager;
        this.onActiveChallengeChanged = onActiveChallengeChanged;

        setSpacing(16);
        setPadding(new Insets(24));
        getStyleClass().add("queue-view-root");

        buildHeader();
        buildActiveChallengeCard();
        buildQueueTableView();
        buildAddChallengeCard();

        refreshQueueData();
    }

    private void buildHeader() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(2);
        Label title = new Label("📋 CHALLENGE QUEUE (FIFO)");
        title.getStyleClass().add("view-header-title");

        Label subtitle = new Label("Organized using a First-In-First-Out (FIFO) Queue data structure for automated lesson progression.");
        subtitle.getStyleClass().add("view-header-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        queueSizeBadge = new Label("0 Challenges in Queue");
        queueSizeBadge.getStyleClass().addAll("badge-pill", "badge-primary");

        header.getChildren().addAll(titleBox, spacer, queueSizeBadge);
        getChildren().add(header);
    }

    private void buildActiveChallengeCard() {
        VBox card = new VBox(8);
        card.setPadding(new Insets(16));
        card.getStyleClass().add("active-queue-card");

        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label badge = new Label("CURRENTLY DEQUEUED & ACTIVE");
        badge.getStyleClass().addAll("badge-pill", "badge-success");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button skipBtn = new Button("Dequeue Next Challenge ⏭");
        skipBtn.getStyleClass().addAll("btn-action", "btn-primary");
        skipBtn.setOnAction(e -> {
            challengeManager.advanceToNextChallenge();
            refreshQueueData();
            if (onActiveChallengeChanged != null) onActiveChallengeChanged.run();
        });

        topRow.getChildren().addAll(badge, spacer, skipBtn);

        activeChallengeLabel = new Label("No active challenge");
        activeChallengeLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #f8fafc;");

        card.getChildren().addAll(topRow, activeChallengeLabel);
        getChildren().add(card);
    }

    private void buildQueueTableView() {
        VBox tableContainer = new VBox(8);
        VBox.setVgrow(tableContainer, Priority.ALWAYS);

        Label tableTitle = new Label("Next Up in Queue (FIFO Order):");
        tableTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #cbd5e1;");

        queueTable = new TableView<>();
        queueTable.getStyleClass().add("dsa-table");
        queueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<TypingChallenge, String> posCol = new TableColumn<>("#");
        posCol.setPrefWidth(50);
        posCol.setMaxWidth(60);
        posCol.setCellValueFactory(cellData -> {
            int idx = queueTable.getItems().indexOf(cellData.getValue()) + 1;
            return new SimpleStringProperty(String.valueOf(idx));
        });

        TableColumn<TypingChallenge, String> titleCol = new TableColumn<>("Challenge Title");
        titleCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTitle()));

        TableColumn<TypingChallenge, String> catCol = new TableColumn<>("Category");
        catCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCategory()));

        TableColumn<TypingChallenge, String> diffCol = new TableColumn<>("Difficulty");
        diffCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDifficulty()));

        TableColumn<TypingChallenge, String> wordsCol = new TableColumn<>("Word Count");
        wordsCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getWordCount() + " words"));

        queueTable.getColumns().addAll(posCol, titleCol, catCol, diffCol, wordsCol);
        tableContainer.getChildren().addAll(tableTitle, queueTable);
        getChildren().add(tableContainer);
    }

    private void buildAddChallengeCard() {
        VBox card = new VBox(10);
        card.setPadding(new Insets(16));
        card.getStyleClass().add("add-card-container");

        Label cardTitle = new Label("➕ Enqueue Custom Challenge (queue.enqueue())");
        cardTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #00d2d3;");

        HBox formRow1 = new HBox(12);
        TextField titleField = new TextField();
        titleField.setPromptText("Challenge Title (e.g., My Code Snippet)");
        HBox.setHgrow(titleField, Priority.ALWAYS);

        TextField catField = new TextField("Custom Practice");
        catField.setPromptText("Category");

        ComboBox<String> diffCombo = new ComboBox<>();
        diffCombo.getItems().addAll("Easy", "Medium", "Hard", "Expert");
        diffCombo.setValue("Medium");

        formRow1.getChildren().addAll(titleField, catField, diffCombo);

        TextArea textArea = new TextArea();
        textArea.setPromptText("Paste or type paragraph text here...");
        textArea.setPrefRowCount(3);
        textArea.setWrapText(true);

        HBox btnRow = new HBox(12);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        Button reloadDefaultsBtn = new Button("Reset Default Queue");
        reloadDefaultsBtn.getStyleClass().add("btn-secondary");
        reloadDefaultsBtn.setOnAction(e -> {
            challengeManager.reloadDefaultQueue();
            refreshQueueData();
            if (onActiveChallengeChanged != null) onActiveChallengeChanged.run();
        });

        Button enqueueBtn = new Button("Enqueue to Queue 📥");
        enqueueBtn.getStyleClass().addAll("btn-action", "btn-primary");
        enqueueBtn.setOnAction(e -> {
            String title = titleField.getText().trim();
            String text = textArea.getText().trim();
            if (title.isEmpty()) title = "Custom Challenge";
            if (!text.isEmpty()) {
                TypingChallenge ch = new TypingChallenge(
                    "custom_" + System.currentTimeMillis(),
                    title, catField.getText().trim(), diffCombo.getValue(),
                    text, 60
                );
                challengeManager.enqueueChallenge(ch);
                titleField.clear();
                textArea.clear();
                refreshQueueData();
            }
        });

        btnRow.getChildren().addAll(reloadDefaultsBtn, enqueueBtn);
        card.getChildren().addAll(cardTitle, formRow1, textArea, btnRow);
        getChildren().add(card);
    }

    public void refreshQueueData() {
        TypingChallenge current = challengeManager.getCurrentChallenge();
        if (current != null) {
            activeChallengeLabel.setText(current.getTitle() + " (" + current.getCategory() +
                    " - " + current.getDifficulty() + ", " + current.getWordCount() + " words)");
        } else {
            activeChallengeLabel.setText("No active challenge in queue.");
        }

        List<TypingChallenge> upcoming = challengeManager.getUpcomingQueueList();
        queueTable.getItems().setAll(upcoming);
        queueSizeBadge.setText(upcoming.size() + " Challenges in Queue");
    }
}

