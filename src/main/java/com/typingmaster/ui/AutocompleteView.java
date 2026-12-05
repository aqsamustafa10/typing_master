package com.typingmaster.ui;

import com.typingmaster.dsa.AutocompleteTrie;
import com.typingmaster.service.TypingEngine;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

/**
 * Autocomplete View:
 * Explicitly demonstrates the AutocompleteTrie prefix tree data structure.
 * Allows interactive prefix queries, live suggestion previews, and inserting new vocabulary.
 */
public class AutocompleteView extends VBox {

    private final TypingEngine engine;
    private TextField prefixField;
    private FlowPane suggestionsFlow;
    private Label trieStatsLabel;
    private TextField newWordField;

    public AutocompleteView(TypingEngine engine) {
        this.engine = engine;

        setSpacing(16);
        setPadding(new Insets(24));
        getStyleClass().add("autocomplete-view-root");

        buildHeader();
        buildInteractiveSearchBox();
        buildSuggestionsArea();
        buildInsertWordSection();

        updateStats();
    }

    private void buildHeader() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(2);
        Label title = new Label("💡 WORD AUTOCOMPLETE LAB (TRIE)");
        title.getStyleClass().add("view-header-title");

        Label subtitle = new Label("Prefix tree enabling instantaneous O(K) word completions for fast keystroke efficiency.");
        subtitle.getStyleClass().add("view-header-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        trieStatsLabel = new Label("0 Words in Trie");
        trieStatsLabel.getStyleClass().addAll("badge-pill", "badge-primary");

        header.getChildren().addAll(titleBox, spacer, trieStatsLabel);
        getChildren().add(header);
    }

    private void buildInteractiveSearchBox() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(16));
        box.getStyleClass().add("active-queue-card");

        Label label = new Label("🔍 Test Prefix Autocomplete (Type prefix e.g. 'al', 'prog', 'sy', 'comp'):");
        label.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #00d2d3;");

        prefixField = new TextField();
        prefixField.setPromptText("Enter word prefix to query Trie...");
        prefixField.setStyle("-fx-font-size: 15px; -fx-padding: 10px;");
        prefixField.textProperty().addListener((obs, oldVal, newVal) -> queryTrie(newVal));

        box.getChildren().addAll(label, prefixField);
        getChildren().add(box);
    }

    private void buildSuggestionsArea() {
        VBox box = new VBox(8);
        VBox.setVgrow(box, Priority.ALWAYS);

        Label label = new Label("Returned Autocomplete Suggestions (Ranked by Trie):");
        label.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #cbd5e1;");

        suggestionsFlow = new FlowPane();
        suggestionsFlow.setHgap(10);
        suggestionsFlow.setVgap(10);
        suggestionsFlow.setPadding(new Insets(16));
        suggestionsFlow.getStyleClass().add("suggestions-flow-container");
        suggestionsFlow.setPrefHeight(180);

        box.getChildren().addAll(label, suggestionsFlow);
        getChildren().add(box);
    }

    private void buildInsertWordSection() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        box.getStyleClass().add("add-card-container");

        Label label = new Label("➕ Insert Custom Word into Trie (trie.insert(word)):");
        label.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #10b981;");

        HBox row = new HBox(12);
        newWordField = new TextField();
        newWordField.setPromptText("Enter a new English or technical word...");
        HBox.setHgrow(newWordField, Priority.ALWAYS);

        Button insertBtn = new Button("Add to Trie 📥");
        insertBtn.getStyleClass().addAll("btn-action", "btn-primary");
        insertBtn.setOnAction(e -> {
            String word = newWordField.getText().trim();
            if (!word.isEmpty()) {
                engine.getAutocompleteTrie().insert(word);
                newWordField.clear();
                updateStats();
                queryTrie(prefixField.getText());
            }
        });

        row.getChildren().addAll(newWordField, insertBtn);
        box.getChildren().addAll(label, row);
        getChildren().add(box);
    }

    private void queryTrie(String prefix) {
        suggestionsFlow.getChildren().clear();
        if (prefix == null || prefix.trim().isEmpty()) {
            Label hint = new Label("Type characters in the prefix input above to query Trie nodes.");
            hint.setStyle("-fx-text-fill: #64748b; -fx-font-style: italic;");
            suggestionsFlow.getChildren().add(hint);
            return;
        }

        List<String> suggestions = engine.getAutocompleteTrie().getWordsWithPrefix(prefix.trim(), 12);
        if (suggestions.isEmpty()) {
            Label noMatch = new Label("No words found matching prefix \"" + prefix + "\" in Trie.");
            noMatch.setStyle("-fx-text-fill: #ef4444; -fx-font-style: italic;");
            suggestionsFlow.getChildren().add(noMatch);
        } else {
            for (int i = 0; i < suggestions.size(); i++) {
                String word = suggestions.get(i);
                Button pill = new Button("#" + (i + 1) + "  " + word);
                pill.getStyleClass().add("autocomplete-pill");
                pill.setOnAction(e -> {
                    prefixField.setText(word);
                });
                suggestionsFlow.getChildren().add(pill);
            }
        }
    }

    private void updateStats() {
        int count = engine.getAutocompleteTrie().getWordCount();
        trieStatsLabel.setText(count + " Words Indexed in Trie");
    }
}

