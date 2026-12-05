package com.typingmaster.ui;

import com.typingmaster.dsa.LeaderboardSearch;
import com.typingmaster.dsa.LeaderboardSorter;
import com.typingmaster.model.PlayerScore;
import com.typingmaster.service.LeaderboardManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

/**
 * Leaderboard View:
 * Explicitly showcases Sorting algorithms (QuickSort & MergeSort) and
 * Binary Search on the Top Players leaderboard.
 */
public class LeaderboardView extends VBox {

    private final LeaderboardManager leaderboardManager;

    private TableView<PlayerScore> scoreTable;
    private ComboBox<LeaderboardSorter.SortCriteria> sortCriteriaCombo;
    private Label sortTelemetryLabel;

    private TextField searchField;
    private RadioButton searchByNameRadio;
    private RadioButton searchByWpmRadio;
    private TextArea searchTraceConsole;

    public LeaderboardView(LeaderboardManager leaderboardManager) {
        this.leaderboardManager = leaderboardManager;

        setSpacing(14);
        setPadding(new Insets(20, 24, 20, 24));
        getStyleClass().add("leaderboard-view-root");

        buildHeader();
        buildSortingControlPanel();
        buildLeaderboardTable();
        buildBinarySearchPanel();

        refreshTable();
    }

    private void buildHeader() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(2);
        Label title = new Label("🏆 TOP PLAYERS LEADERBOARD");
        title.getStyleClass().add("view-header-title");

        Label subtitle = new Label("High scores organized via QuickSort & MergeSort. Instant O(log N) lookup via Binary Search.");
        subtitle.getStyleClass().add("view-header-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = new Button("🔄 Reload Scores");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> refreshTable());

        header.getChildren().addAll(titleBox, spacer, refreshBtn);
        getChildren().add(header);
    }

    private void buildSortingControlPanel() {
        HBox panel = new HBox(12);
        panel.setAlignment(Pos.CENTER_LEFT);
        panel.setPadding(new Insets(10, 16, 10, 16));
        panel.getStyleClass().add("sorting-control-panel");

        Label sortLabel = new Label("Sort By:");
        sortLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-weight: bold; -fx-font-size: 13px;");

        sortCriteriaCombo = new ComboBox<>();
        sortCriteriaCombo.getItems().addAll(LeaderboardSorter.SortCriteria.values());
        sortCriteriaCombo.setValue(LeaderboardSorter.SortCriteria.NET_WPM_DESC);
        sortCriteriaCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(LeaderboardSorter.SortCriteria item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText("");
                else setText(item.getLabel());
            }
        });
        sortCriteriaCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(LeaderboardSorter.SortCriteria item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText("");
                else setText(item.getLabel());
            }
        });

        Button quickSortBtn = new Button("⚡ Run QuickSort");
        quickSortBtn.getStyleClass().addAll("btn-action", "btn-primary");
        quickSortBtn.setOnAction(e -> {
            LeaderboardSorter.SortCriteria criteria = sortCriteriaCombo.getValue();
            LeaderboardSorter.SortMetrics metrics = leaderboardManager.applyQuickSort(criteria);
            displaySortTelemetry(metrics);
            refreshTable();
        });

        Button mergeSortBtn = new Button("🔄 Run MergeSort");
        mergeSortBtn.getStyleClass().addAll("btn-action", "btn-secondary");
        mergeSortBtn.setOnAction(e -> {
            LeaderboardSorter.SortCriteria criteria = sortCriteriaCombo.getValue();
            LeaderboardSorter.SortMetrics metrics = leaderboardManager.applyMergeSort(criteria);
            displaySortTelemetry(metrics);
            refreshTable();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        sortTelemetryLabel = new Label("QuickSort Ready: 0 comparisons");
        sortTelemetryLabel.setStyle("-fx-text-fill: #00d2d3; -fx-font-size: 12px; -fx-font-weight: bold;");

        panel.getChildren().addAll(sortLabel, sortCriteriaCombo, quickSortBtn, mergeSortBtn, spacer, sortTelemetryLabel);
        getChildren().add(panel);
    }

    private void displaySortTelemetry(LeaderboardSorter.SortMetrics m) {
        if (m == null) return;
        double micros = m.executionTimeNanos / 1000.0;
        sortTelemetryLabel.setText(String.format("%s: %d comparisons, %d swaps (%.2f µs)",
                m.algorithmName, m.comparisons, m.swaps, micros));
    }

    private void buildLeaderboardTable() {
        scoreTable = new TableView<>();
        scoreTable.getStyleClass().add("dsa-table");
        scoreTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        scoreTable.setPrefHeight(200);

        TableColumn<PlayerScore, String> rankCol = new TableColumn<>("Rank");
        rankCol.setMaxWidth(60);
        rankCol.setCellValueFactory(data -> new SimpleStringProperty("#" + data.getValue().getRank()));

        TableColumn<PlayerScore, String> nameCol = new TableColumn<>("Player Name");
        nameCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getPlayerName()));

        TableColumn<PlayerScore, String> netWpmCol = new TableColumn<>("Net WPM");
        netWpmCol.setCellValueFactory(data -> new SimpleStringProperty(String.format("%.1f", data.getValue().getNetWpm())));

        TableColumn<PlayerScore, String> grossCol = new TableColumn<>("Gross WPM");
        grossCol.setCellValueFactory(data -> new SimpleStringProperty(String.format("%.1f", data.getValue().getGrossWpm())));

        TableColumn<PlayerScore, String> accCol = new TableColumn<>("Accuracy");
        accCol.setCellValueFactory(data -> new SimpleStringProperty(String.format("%.1f%%", data.getValue().getAccuracy())));

        TableColumn<PlayerScore, String> errCol = new TableColumn<>("Errors");
        errCol.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getErrors())));

        TableColumn<PlayerScore, String> scoreCol = new TableColumn<>("Score Pts");
        scoreCol.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getScore())));

        TableColumn<PlayerScore, String> titleCol = new TableColumn<>("Challenge Title");
        titleCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getChallengeTitle()));

        TableColumn<PlayerScore, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getFormattedDate()));

        scoreTable.getColumns().addAll(rankCol, nameCol, netWpmCol, grossCol, accCol, errCol, scoreCol, titleCol, dateCol);
        getChildren().add(scoreTable);
    }

    private void buildBinarySearchPanel() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(14));
        box.getStyleClass().add("binary-search-card");

        HBox topRow = new HBox(12);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label searchTitle = new Label("🔍 Binary Search (O(log N)):");
        searchTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #10b981;");

        ToggleGroup tg = new ToggleGroup();
        searchByNameRadio = new RadioButton("By Player Name");
        searchByNameRadio.setToggleGroup(tg);
        searchByNameRadio.setSelected(true);
        searchByNameRadio.setStyle("-fx-text-fill: #e2e8f0;");

        searchByWpmRadio = new RadioButton("By Target WPM");
        searchByWpmRadio.setToggleGroup(tg);
        searchByWpmRadio.setStyle("-fx-text-fill: #e2e8f0;");

        searchField = new TextField();
        searchField.setPromptText("Enter player name (e.g. 'Alex Mercer') or WPM...");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button executeSearchBtn = new Button("Execute Binary Search 🎯");
        executeSearchBtn.getStyleClass().addAll("btn-action", "btn-search");
        executeSearchBtn.setOnAction(e -> runBinarySearch());

        topRow.getChildren().addAll(searchTitle, searchByNameRadio, searchByWpmRadio, searchField, executeSearchBtn);

        searchTraceConsole = new TextArea();
        searchTraceConsole.setPromptText("Binary Search algorithm execution steps and comparison trace will display here...");
        searchTraceConsole.setPrefRowCount(4);
        searchTraceConsole.setEditable(false);
        searchTraceConsole.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px; -fx-control-inner-background: #0f172a; -fx-text-fill: #38bdf8;");

        box.getChildren().addAll(topRow, searchTraceConsole);
        getChildren().add(box);
    }

    private void runBinarySearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            searchTraceConsole.setText("Please enter a player name or target WPM to search.");
            return;
        }

        LeaderboardSearch.SearchResult result;
        if (searchByNameRadio.isSelected()) {
            result = leaderboardManager.searchByName(query);
            sortCriteriaCombo.setValue(LeaderboardSorter.SortCriteria.NAME_ASC);
        } else {
            try {
                double targetWpm = Double.parseDouble(query);
                result = leaderboardManager.searchByWpm(targetWpm);
                sortCriteriaCombo.setValue(LeaderboardSorter.SortCriteria.NET_WPM_DESC);
            } catch (NumberFormatException ex) {
                searchTraceConsole.setText("Invalid numeric WPM input: \"" + query + "\"");
                return;
            }
        }

        refreshTable();

        StringBuilder sb = new StringBuilder();
        for (String step : result.getSteps()) {
            sb.append(step).append("\n");
        }
        searchTraceConsole.setText(sb.toString());

        if (result.isFound() && result.getScore() != null) {
            scoreTable.getSelectionModel().select(result.getIndex());
            scoreTable.scrollTo(result.getIndex());
        }
    }

    public void refreshTable() {
        List<PlayerScore> scores = leaderboardManager.getAllScores();
        scoreTable.getItems().setAll(scores);
    }
}

