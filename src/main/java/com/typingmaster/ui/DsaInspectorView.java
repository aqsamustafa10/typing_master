package com.typingmaster.ui;

import com.typingmaster.dsa.StringMatcher;
import com.typingmaster.service.ChallengeManager;
import com.typingmaster.service.LeaderboardManager;
import com.typingmaster.service.TypingEngine;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/**
 * DSA Architecture Inspector View:
 * Educational dashboard detailing the role and live state of all 8 Data Structures
 * and Algorithms explicitly specified in the project requirements.
 */
public class DsaInspectorView extends ScrollPane {

    private final TypingEngine engine;
    private final ChallengeManager challengeManager;
    private final LeaderboardManager leaderboardManager;

    public DsaInspectorView(TypingEngine engine, ChallengeManager challengeManager, LeaderboardManager leaderboardManager) {
        this.engine = engine;
        this.challengeManager = challengeManager;
        this.leaderboardManager = leaderboardManager;

        setFitToWidth(true);
        getStyleClass().add("inspector-scroll");

        VBox content = new VBox(16);
        content.setPadding(new Insets(24));
        content.getStyleClass().add("inspector-view-root");

        buildHeader(content);
        buildDsaCards(content);

        setContent(content);
    }

    private void buildHeader(VBox content) {
        VBox titleBox = new VBox(2);
        Label title = new Label("⚙ DATA STRUCTURES & ALGORITHMS ARCHITECTURE");
        title.getStyleClass().add("view-header-title");

        Label subtitle = new Label("Complete breakdown of how all 8 required DSAs operate within this Typing Master clone.");
        subtitle.getStyleClass().add("view-header-subtitle");
        titleBox.getChildren().addAll(title, subtitle);
        content.getChildren().add(titleBox);
    }

    private void buildDsaCards(VBox content) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);

        // 1. Array
        int charArrayLen = engine.getTargetChars() != null ? engine.getTargetChars().size() : 0;
        VBox c1 = createDsaCard("1. Array (CustomArray)", "Words aur characters store karna",
                "• Stores target paragraph characters (Character[]) with O(1) random index access.\n" +
                "• Stores tokenized words (String[]) for word boundaries and line wrapping.\n" +
                "• Live State: Array size = " + charArrayLen + " characters loaded.");

        // 2. String Matching
        VBox c2 = createDsaCard("2. String Matching (StringMatcher)", "Typed text aur original text compare karna",
                "• Exact character-by-character comparison on every key event.\n" +
                "• Knuth-Morris-Pratt (KMP) for pattern search across challenge text.\n" +
                "• Levenshtein Distance Matrix (DP) to grade typo severity.\n" +
                "• Standard Gross WPM, Net WPM, and Accuracy % formula calculations.");

        // 3. Stack
        int stackSize = engine.getUndoStack().size();
        VBox c3 = createDsaCard("3. Stack (TypingStack)", "Undo typing",
                "• Every keystroke is packaged as a TypingAction and pushed onto the LIFO stack.\n" +
                "• Triggering Undo (Ctrl+Z or Undo button) pops the top action.\n" +
                "• Reverts character state, adjusts cursor index, and rolls back mistake counters.\n" +
                "• Live State: Current Undo Stack depth = " + stackSize + " actions.");

        // 4. Queue
        int queueSize = challengeManager.getQueueSize();
        VBox c4 = createDsaCard("4. Queue (ChallengeQueue)", "Next typing challenges",
                "• Organizes upcoming typing paragraphs in a First-In-First-Out (FIFO) pipeline.\n" +
                "• Users progress through challenges in sequence (enqueue / dequeue).\n" +
                "• Live State: " + queueSize + " upcoming challenges queued up.");

        // 5. HashMap
        int hashmapSize = engine.getMistakeMap().size();
        VBox c5 = createDsaCard("5. HashMap (MistakeHashMap)", "Character frequency aur mistakes",
                "• Separate chaining hash table with prime bucket distribution and auto-rehashing.\n" +
                "• Maps Character -> KeyStat (total attempts, mistake count, error rate %).\n" +
                "• Identifies 'Problem Keys' to recommend focused typing practice.\n" +
                "• Live State: " + hashmapSize + " character keys tracked in HashMap.");

        // 6. Trie
        int trieWords = engine.getAutocompleteTrie().getWordCount();
        VBox c6 = createDsaCard("6. Trie (AutocompleteTrie)", "Word autocomplete",
                "• Multi-branch prefix tree enabling O(K) prefix lookups (K = prefix length).\n" +
                "• Populated with English vocabulary and challenge paragraph words.\n" +
                "• Surfaces live autocomplete suggestion pills: hitting [Tab] autocompletes word.\n" +
                "• Live State: " + trieWords + " words indexed in Trie nodes.");

        // 7. Sorting
        VBox c7 = createDsaCard("7. Sorting (LeaderboardSorter)", "Top players leaderboard",
                "• Implements custom QuickSort (median-of-three pivot) and MergeSort (divide & conquer).\n" +
                "• Sorts leaderboard by Net WPM, Accuracy %, Score Points, and Player Name.\n" +
                "• Telemetry calculates comparisons, swaps, and execution time in microseconds.");

        // 8. Binary Search
        VBox c8 = createDsaCard("8. Binary Search (LeaderboardSearch)", "Leaderboard mein player search",
                "• Executes O(log N) binary search on sorted leaderboard entries.\n" +
                "• Binary search by Player Name on alphabetical array.\n" +
                "• Binary search by Net WPM / Score threshold on descending array.\n" +
                "• Outputs step-by-step trace console showing low, mid, and high pointers.");

        grid.add(c1, 0, 0);
        grid.add(c2, 1, 0);
        grid.add(c3, 0, 1);
        grid.add(c4, 1, 1);
        grid.add(c5, 0, 2);
        grid.add(c6, 1, 2);
        grid.add(c7, 0, 3);
        grid.add(c8, 1, 3);

        content.getChildren().add(grid);
    }

    private VBox createDsaCard(String title, String subtitle, String details) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(16));
        card.getStyleClass().add("dsa-inspector-card");
        card.setPrefWidth(420);

        Label t = new Label(title);
        t.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #00d2d3;");

        Label st = new Label(subtitle);
        st.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #f59e0b;");

        Label d = new Label(details);
        d.setWrapText(true);
        d.setStyle("-fx-font-size: 12px; -fx-text-fill: #cbd5e1; -fx-line-spacing: 3px;");

        card.getChildren().addAll(t, st, d);
        return card;
    }
}

