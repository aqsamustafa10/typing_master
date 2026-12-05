package com.typingmaster.ui;

import com.typingmaster.service.ChallengeManager;
import com.typingmaster.service.LeaderboardManager;
import com.typingmaster.service.TypingEngine;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * Main Application Window:
 * Houses the left navigation sidebar and dynamic content area.
 */
public class MainWindow extends BorderPane {

    private final TypingEngine engine;
    private final ChallengeManager challengeManager;
    private final LeaderboardManager leaderboardManager;

    private StackPane contentArea;
    private final List<Button> navButtons = new ArrayList<>();

    // Views
    private TypingTestView typingTestView;
    private ChallengeQueueView queueView;
    private AnalyticsView analyticsView;
    private AutocompleteView autocompleteView;
    private LeaderboardView leaderboardView;
    private DsaInspectorView dsaInspectorView;
    private MultiplayerView multiplayerView;

    private Label statusLabel;

    public MainWindow(Stage stage) {
        this.engine = new TypingEngine();
        this.challengeManager = new ChallengeManager();
        this.leaderboardManager = new LeaderboardManager();

        getStyleClass().add("main-window-root");

        buildViews();
        setLeft(buildSidebar());
        setCenter(contentArea);
        setBottom(buildStatusBar());

        // Default view: Typing Test
        switchView(0);

        if (stage != null) {
            stage.setOnCloseRequest(e -> {
                if (multiplayerView != null) {
                    multiplayerView.cleanup();
                }
            });
        }
    }

    private void buildViews() {
        contentArea = new StackPane();
        contentArea.getStyleClass().add("content-area-root");

        typingTestView = new TypingTestView(engine, challengeManager, leaderboardManager);
        queueView = new ChallengeQueueView(challengeManager, () -> {
            typingTestView.loadActiveChallenge();
        });
        analyticsView = new AnalyticsView(engine);
        autocompleteView = new AutocompleteView(engine);
        leaderboardView = new LeaderboardView(leaderboardManager);
        dsaInspectorView = new DsaInspectorView(engine, challengeManager, leaderboardManager);
        multiplayerView = new MultiplayerView();

        contentArea.getChildren().addAll(typingTestView, queueView, analyticsView,
                                        autocompleteView, leaderboardView, dsaInspectorView,
                                        multiplayerView);
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.setPadding(new Insets(20, 14, 20, 14));
        sidebar.setPrefWidth(240);
        sidebar.getStyleClass().add("sidebar-root");

        // Branding
        VBox brandBox = new VBox(2);
        brandBox.setAlignment(Pos.CENTER_LEFT);
        brandBox.setPadding(new Insets(0, 0, 16, 8));

        Label brandTitle = new Label("TYPING MASTER");
        brandTitle.getStyleClass().add("brand-title");

        Label brandSub = new Label("CHALLENGE EDITION");
        brandSub.getStyleClass().add("brand-subtitle");
        brandBox.getChildren().addAll(brandTitle, brandSub);

        // Navigation Buttons
        VBox navBox = new VBox(6);
        navBox.setAlignment(Pos.TOP_CENTER);

        navBox.getChildren().add(createNavButton("⌨  Typing Challenge", 0));
        navBox.getChildren().add(createNavButton("📋  Challenge Queue", 1));
        navBox.getChildren().add(createNavButton("📊  Mistake Analytics", 2));
        navBox.getChildren().add(createNavButton("💡  Trie Autocomplete", 3));
        navBox.getChildren().add(createNavButton("🏆  Top Leaderboard", 4));
        navBox.getChildren().add(createNavButton("⚙  DSA Inspector", 5));
        navBox.getChildren().add(createNavButton("🌐  Multiplayer Race", 6));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        // Sidebar DSA Info Card
        VBox dsaInfoCard = new VBox(4);
        dsaInfoCard.setPadding(new Insets(10));
        dsaInfoCard.getStyleClass().add("sidebar-dsa-card");

        Label dsaTitle = new Label("8 DSA INTEGRATED");
        dsaTitle.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #00d2d3;");

        Label dsaList = new Label("Array • KMP Matching\nStack • Queue • HashMap\nTrie • QuickSort • BinarySearch");
        dsaList.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8; -fx-line-spacing: 2px;");
        dsaInfoCard.getChildren().addAll(dsaTitle, dsaList);

        sidebar.getChildren().addAll(brandBox, navBox, spacer, dsaInfoCard);
        return sidebar;
    }

    private Button createNavButton(String text, int viewIndex) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.getStyleClass().add("nav-button");

        btn.setOnAction(e -> switchView(viewIndex));
        navButtons.add(btn);
        return btn;
    }

    private void switchView(int index) {
        // Update nav button active classes
        for (int i = 0; i < navButtons.size(); i++) {
            if (i == index) {
                navButtons.get(i).getStyleClass().add("nav-button-active");
            } else {
                navButtons.get(i).getStyleClass().remove("nav-button-active");
            }
        }

        typingTestView.setVisible(index == 0);
        queueView.setVisible(index == 1);
        analyticsView.setVisible(index == 2);
        autocompleteView.setVisible(index == 3);
        leaderboardView.setVisible(index == 4);
        dsaInspectorView.setVisible(index == 5);
        multiplayerView.setVisible(index == 6);

        switch (index) {
            case 0 -> {
                typingTestView.requestFocus();
                statusLabel.setText("Active: Typing Challenge (Press any key to begin 60-second test)");
            }
            case 1 -> {
                queueView.refreshQueueData();
                statusLabel.setText("Active: Challenge Queue Manager (FIFO queue for next paragraphs)");
            }
            case 2 -> {
                analyticsView.refreshAnalytics();
                statusLabel.setText("Active: Character Frequency & Mistake Analytics (MistakeHashMap)");
            }
            case 3 -> {
                statusLabel.setText("Active: Word Autocomplete Lab (AutocompleteTrie prefix tree)");
            }
            case 4 -> {
                leaderboardView.refreshTable();
                statusLabel.setText("Active: Top Players Leaderboard (QuickSort, MergeSort & Binary Search)");
            }
            case 5 -> {
                statusLabel.setText("Active: DSA Architecture Inspector (Live status of all 8 algorithms)");
            }
            case 6 -> {
                statusLabel.setText("Active: 🌐 Multiplayer Race (Challenge a friend on LAN via room code)");
            }
        }
    }

    private HBox buildStatusBar() {
        HBox status = new HBox(12);
        status.setPadding(new Insets(6, 16, 6, 16));
        status.setAlignment(Pos.CENTER_LEFT);
        status.getStyleClass().add("status-bar-root");

        statusLabel = new Label("Typing Master Challenge Ready. Type paragraph to begin.");
        statusLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label dsaBadge = new Label("JavaFX 21 • Modern DSA • 100% Offline");
        dsaBadge.setStyle("-fx-text-fill: #00d2d3; -fx-font-size: 11px; -fx-font-weight: bold;");

        status.getChildren().addAll(statusLabel, spacer, dsaBadge);
        return status;
    }
}

