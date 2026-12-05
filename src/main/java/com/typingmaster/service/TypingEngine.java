package com.typingmaster.service;

import com.typingmaster.dsa.*;
import com.typingmaster.model.KeyStat;
import com.typingmaster.model.TestResult;
import com.typingmaster.model.TypingAction;
import com.typingmaster.model.TypingChallenge;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Core Typing Engine:
 * Coordinates all 8 DSAs:
 * - Array: Stores target characters and words.
 * - String Matching: Compares typed characters, computes WPM, Accuracy, Edit Distance.
 * - Stack: Reversible keystrokes and word undo.
 * - HashMap: Character frequency and typo tracking.
 * - Trie: Real-time word prefix autocompletion.
 */
public class TypingEngine {

    public interface EngineListener {
        void onKeystrokeProcessed(int cursorIndex, boolean correct, char typedChar, char expectedChar);
        void onStatsUpdated(double grossWpm, double netWpm, double accuracy, int mistakes, int stackSize);
        void onTimeTick(int secondsRemaining, double secondsElapsed);
        void onAutocompleteUpdated(List<String> suggestions, String currentPrefix);
        void onTestCompleted(TestResult result);
    }

    private TypingChallenge currentChallenge;
    private int durationSeconds = 60; // Default 60 seconds

    // DSA 1: Array - Storing characters and words
    private CustomArray<Character> targetChars;
    private CustomArray<String> targetWords;
    private CustomArray<StringMatcher.MatchStatus> charStatuses;

    // DSA 2: String Matching - State
    private int cursorIndex = 0;
    private int totalKeystrokes = 0;
    private int correctKeystrokes = 0;
    private int mistakeCount = 0;

    // DSA 3: Stack - Undo typing
    private final TypingStack<TypingAction> undoStack;

    // DSA 5: HashMap - Character frequency & mistakes
    private final MistakeHashMap<Character, KeyStat> mistakeMap;

    // DSA 6: Trie - Word autocomplete
    private final AutocompleteTrie autocompleteTrie;

    // Timer & State
    private Timeline timer;
    private double secondsElapsed = 0;
    private int secondsRemaining = 60;
    private boolean isRunning = false;
    private boolean isFinished = false;

    private EngineListener listener;

    public TypingEngine() {
        this.undoStack = new TypingStack<>();
        this.mistakeMap = new MistakeHashMap<>();
        this.autocompleteTrie = new AutocompleteTrie();
        seedDictionary();
    }

    public void setListener(EngineListener listener) {
        this.listener = listener;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
        this.secondsRemaining = durationSeconds;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    /**
     * Initializes the engine with a new Typing Challenge.
     * Populates Array and Trie.
     */
    public void loadChallenge(TypingChallenge challenge) {
        stopTimer();
        this.currentChallenge = challenge;
        this.cursorIndex = 0;
        this.totalKeystrokes = 0;
        this.correctKeystrokes = 0;
        this.mistakeCount = 0;
        this.secondsElapsed = 0;
        this.secondsRemaining = durationSeconds;
        this.isRunning = false;
        this.isFinished = false;

        undoStack.clear();
        mistakeMap.clear();

        String rawText = challenge != null ? challenge.getText() : "";
        // DSA 1: Array Initialization
        this.targetChars = new CustomArray<>(rawText.length());
        this.charStatuses = new CustomArray<>(rawText.length());
        for (int i = 0; i < rawText.length(); i++) {
            char c = rawText.charAt(i);
            targetChars.add(c);
            charStatuses.add(StringMatcher.MatchStatus.PENDING);
            // Pre-seed character in mistakeMap
            if (!mistakeMap.containsKey(c)) {
                mistakeMap.put(c, new KeyStat(c));
            }
        }

        // Split into words array
        String[] words = rawText.split("\\s+");
        this.targetWords = new CustomArray<>(words.length);
        for (String w : words) {
            targetWords.add(w);
            autocompleteTrie.insert(w); // Add challenge words to Trie
        }

        if (listener != null) {
            listener.onStatsUpdated(0, 0, 100.0, 0, 0);
            listener.onTimeTick(secondsRemaining, 0);
            updateAutocompleteSuggestions();
        }
    }

    /**
     * Process a typed character.
     */
    public synchronized void processCharacter(char typedChar) {
        if (isFinished || targetChars == null || cursorIndex >= targetChars.size()) {
            return;
        }

        // Start timer on first keystroke
        if (!isRunning) {
            startTimer();
        }

        char expected = targetChars.get(cursorIndex);
        boolean isMatch = StringMatcher.isMatch(expected, typedChar);

        totalKeystrokes++;
        if (isMatch) {
            correctKeystrokes++;
            charStatuses.set(cursorIndex, StringMatcher.MatchStatus.CORRECT);
            SoundService.playKeyClick();
        } else {
            mistakeCount++;
            charStatuses.set(cursorIndex, StringMatcher.MatchStatus.INCORRECT);
            SoundService.playErrorBeep();
        }

        // DSA 5: HashMap - Record character attempt & mistake
        KeyStat stat = mistakeMap.get(expected);
        if (stat == null) {
            stat = new KeyStat(expected);
            mistakeMap.put(expected, stat);
        }
        stat.recordAttempt(!isMatch);

        // DSA 3: Stack - Push action for undo capability
        TypingAction action = new TypingAction(cursorIndex, typedChar, expected, !isMatch);
        undoStack.push(action);

        int processedIndex = cursorIndex;
        cursorIndex++;

        // Notify UI listener
        if (listener != null) {
            listener.onKeystrokeProcessed(processedIndex, isMatch, typedChar, expected);
            dispatchStats();
            updateAutocompleteSuggestions();
        }

        // Check if paragraph is completed
        if (cursorIndex >= targetChars.size()) {
            finishTest();
        }
    }

    /**
     * DSA 3: Stack - Undo Typing
     * Pops top action and reverts character state, cursor, and stats.
     */
    public synchronized boolean undoLastAction() {
        if (undoStack.isEmpty() || cursorIndex <= 0) {
            return false;
        }

        TypingAction action = undoStack.pop();
        cursorIndex = action.getIndex();
        charStatuses.set(cursorIndex, StringMatcher.MatchStatus.PENDING);

        totalKeystrokes--;
        if (action.wasMistake()) {
            mistakeCount--;
        } else {
            correctKeystrokes--;
        }

        // Rollback HashMap entry
        KeyStat stat = mistakeMap.get(action.getExpectedChar());
        if (stat != null) {
            stat.rollbackAttempt(action.wasMistake());
        }

        if (listener != null) {
            char expected = targetChars.get(cursorIndex);
            listener.onKeystrokeProcessed(cursorIndex, true, ' ', expected);
            dispatchStats();
            updateAutocompleteSuggestions();
        }
        return true;
    }

    /**
     * DSA 3: Stack - Undo Word
     * Pops keystrokes until previous word boundary.
     */
    public synchronized void undoLastWord() {
        if (undoStack.isEmpty()) return;

        // Skip trailing spaces if on space
        while (!undoStack.isEmpty() && targetChars.get(cursorIndex - 1) == ' ') {
            undoLastAction();
        }
        // Undo non-space characters of the current/previous word
        while (!undoStack.isEmpty() && targetChars.get(cursorIndex - 1) != ' ') {
            undoLastAction();
        }
    }

    /**
     * DSA 6: Trie - Apply Autocomplete Word
     * Types out the remainder of the word automatically.
     */
    public synchronized void applyAutocomplete(String suggestion) {
        if (suggestion == null || suggestion.isEmpty() || isFinished) return;

        String currentPrefix = getCurrentWordPrefix();
        if (suggestion.toLowerCase().startsWith(currentPrefix.toLowerCase())) {
            String suffix = suggestion.substring(currentPrefix.length());
            for (int i = 0; i < suffix.length(); i++) {
                if (cursorIndex < targetChars.size()) {
                    processCharacter(suffix.charAt(i));
                }
            }
            // If next character in target is a space, type space to conclude word
            if (cursorIndex < targetChars.size() && targetChars.get(cursorIndex) == ' ') {
                processCharacter(' ');
            }
        }
    }

    private String getCurrentWordPrefix() {
        if (cursorIndex <= 0 || targetChars == null) return "";
        StringBuilder sb = new StringBuilder();
        int idx = cursorIndex - 1;
        while (idx >= 0 && targetChars.get(idx) != ' ') {
            TypingAction action = findActionAtIndex(idx);
            if (action != null) {
                sb.insert(0, action.getTypedChar());
            } else {
                sb.insert(0, targetChars.get(idx));
            }
            idx--;
        }
        return sb.toString();
    }

    private TypingAction findActionAtIndex(int idx) {
        // Stack search or peek
        return null;
    }

    private void updateAutocompleteSuggestions() {
        if (listener == null) return;
        String prefix = getCurrentWordPrefix();
        if (prefix.length() >= 1) {
            List<String> suggestions = autocompleteTrie.getWordsWithPrefix(prefix, 4);
            listener.onAutocompleteUpdated(suggestions, prefix);
        } else {
            listener.onAutocompleteUpdated(new ArrayList<>(), "");
        }
    }

    private void startTimer() {
        isRunning = true;
        timer = new Timeline(new KeyFrame(Duration.millis(500), event -> {
            secondsElapsed += 0.5;
            if (durationSeconds > 0) {
                secondsRemaining = (int) Math.max(0, Math.ceil(durationSeconds - secondsElapsed));
            }
            if (listener != null) {
                listener.onTimeTick(secondsRemaining, secondsElapsed);
                dispatchStats();
            }

            if (durationSeconds > 0 && secondsElapsed >= durationSeconds) {
                finishTest();
            }
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        isRunning = false;
    }

    private void finishTest() {
        stopTimer();
        isFinished = true;
        SoundService.playCompletionChime();

        double grossWpm = StringMatcher.calculateGrossWpm(totalKeystrokes, secondsElapsed);
        double netWpm = StringMatcher.calculateNetWpm(totalKeystrokes, mistakeCount, secondsElapsed);
        double accuracy = StringMatcher.calculateAccuracy(totalKeystrokes, mistakeCount);
        List<KeyStat> problemKeys = mistakeMap.getTopProblemKeys(5);

        TestResult result = new TestResult(
            currentChallenge != null ? currentChallenge.getTitle() : "Typing Challenge",
            grossWpm, netWpm, accuracy, totalKeystrokes, correctKeystrokes, mistakeCount,
            secondsElapsed, problemKeys
        );

        if (listener != null) {
            Platform.runLater(() -> listener.onTestCompleted(result));
        }
    }

    private void dispatchStats() {
        double grossWpm = StringMatcher.calculateGrossWpm(totalKeystrokes, secondsElapsed);
        double netWpm = StringMatcher.calculateNetWpm(totalKeystrokes, mistakeCount, secondsElapsed);
        double accuracy = StringMatcher.calculateAccuracy(totalKeystrokes, mistakeCount);
        if (listener != null) {
            listener.onStatsUpdated(grossWpm, netWpm, accuracy, mistakeCount, undoStack.size());
        }
    }

    public char getNextExpectedChar() {
        if (targetChars != null && cursorIndex < targetChars.size()) {
            return targetChars.get(cursorIndex);
        }
        return ' ';
    }

    public CustomArray<Character> getTargetChars() {
        return targetChars;
    }

    public CustomArray<StringMatcher.MatchStatus> getCharStatuses() {
        return charStatuses;
    }

    public int getCursorIndex() {
        return cursorIndex;
    }

    public MistakeHashMap<Character, KeyStat> getMistakeMap() {
        return mistakeMap;
    }

    public AutocompleteTrie getAutocompleteTrie() {
        return autocompleteTrie;
    }

    public TypingStack<TypingAction> getUndoStack() {
        return undoStack;
    }

    public boolean isRunning() {
        return isRunning;
    }

    public boolean isFinished() {
        return isFinished;
    }

    private void seedDictionary() {
        // Seed high frequency English words for autocomplete
        String[] commonWords = {
            "algorithm", "array", "binary", "computer", "data", "developer", "execution",
            "frequency", "function", "hashmap", "keystroke", "leaderboard", "matching",
            "master", "memory", "modern", "operation", "paragraph", "precision", "programming",
            "queue", "random", "search", "sorting", "software", "speed", "stack", "string",
            "structure", "system", "technology", "typing", "undo", "variable", "virtual",
            "accuracy", "challenge", "performance", "practice", "keyboard", "practice",
            "champion", "efficiency", "intelligence", "network", "problem", "solution"
        };
        for (String w : commonWords) {
            autocompleteTrie.insert(w);
        }
    }
}

