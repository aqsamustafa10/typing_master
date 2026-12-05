package com.typingmaster.multiplayer;

import com.typingmaster.dsa.StringMatcher;
import com.typingmaster.service.SoundService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.util.Duration;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * MultiplayerSession - orchestrates a live multiplayer typing race.
 *
 * This sits between the UI and the network layer.
 * It tracks:
 *   - The paragraph text
 *   - The local player's typing progress
 *   - The remote opponent's reported progress
 *   - Timer for the 60-second race
 *   - WPM/Accuracy calculations in real-time
 *
 * When the game finishes (either timer or paragraph complete), it sends
 * the final score to the server and waits for the RESULT message.
 */
public class MultiplayerSession {

    public enum State { LOBBY, COUNTDOWN, RACING, FINISHED }

    // Callbacks → UI
    public interface SessionListener {
        void onCountdown(int secondsLeft);
        void onStart(String paragraphText);
        void onOpponentProgress(double wpm, double accuracy);
        void onOpponentFinished(double wpm, double accuracy, int errors, double time);
        void onTimeTick(int secondsRemaining, double elapsed);
        void onStatsUpdated(double grossWpm, double netWpm, double accuracy, int mistakes);
        void onCharProcessed(int index, boolean correct);
        void onResult(String winner, double myWpm, double myAcc, double oppWpm, double oppAcc);
        void onOpponentLeft();
        void onError(String msg);
        void onLog(String msg);
    }

    private final GameClient client;
    private volatile State state = State.LOBBY;

    private String paragraphText = "";
    private char[] targetChars = new char[0];
    private boolean[] charCorrect;
    private int cursorIndex = 0;
    private int totalKeystrokes = 0;
    private int mistakes = 0;

    private int durationSeconds = 60;
    private double secondsElapsed = 0;
    private int secondsRemaining = 60;

    private Timeline raceTimer;
    private Timeline progressBroadcastTimer;

    private SessionListener listener;
    private volatile boolean finishSent = false;

    public MultiplayerSession(GameClient client) {
        this.client = client;
        client.setOnMessage(this::handleServerMessage);
        client.setOnError(msg -> Platform.runLater(() -> {
            if (listener != null) listener.onError(msg);
        }));
    }

    public void setListener(SessionListener l) { this.listener = l; }

    public State getState() { return state; }

    public String getParagraphText() { return paragraphText; }

    // ─── Server message dispatcher ────────────────────────────────────────────
    private void handleServerMessage(String[] parts) {
        Platform.runLater(() -> {
            switch (parts[0]) {
                case GameProtocol.MSG_WELCOME -> log("Connected as: " + get(parts,1));
                case GameProtocol.MSG_OPPONENT -> log("Opponent: " + get(parts,1));
                case GameProtocol.MSG_PARAGRAPH -> loadParagraph(get(parts,1));
                case GameProtocol.MSG_COUNTDOWN -> {
                    int secs = safeInt(get(parts,1));
                    if (listener != null) listener.onCountdown(secs);
                    log("Starting in " + secs + "...");
                }
                case GameProtocol.MSG_START -> beginRace();
                case GameProtocol.MSG_OPPONENT_PROGRESS -> {
                    double w = safeDouble(get(parts,1));
                    double a = safeDouble(get(parts,2));
                    if (listener != null) listener.onOpponentProgress(w, a);
                }
                case GameProtocol.MSG_OPPONENT_FINISHED -> {
                    double w = safeDouble(get(parts,1));
                    double a = safeDouble(get(parts,2));
                    int e   = safeInt(get(parts,3));
                    double t = safeDouble(get(parts,4));
                    if (listener != null) listener.onOpponentFinished(w, a, e, t);
                    log("Opponent finished: " + String.format("%.1f", w) + " WPM");
                }
                case GameProtocol.MSG_RESULT -> {
                    state = State.FINISHED;
                    stopTimers();
                    String winner = get(parts,1);
                    double myW   = safeDouble(get(parts,2));
                    double myA   = safeDouble(get(parts,3));
                    double oppW  = safeDouble(get(parts,4));
                    double oppA  = safeDouble(get(parts,5));
                    if (listener != null) listener.onResult(winner, myW, myA, oppW, oppA);
                    SoundService.playCompletionChime();
                }
                case GameProtocol.MSG_OPPONENT_LEFT -> {
                    log("Opponent has left the game.");
                    stopTimers();
                    if (listener != null) listener.onOpponentLeft();
                }
                case GameProtocol.MSG_ERROR -> {
                    log("Server error: " + get(parts,1));
                    if (listener != null) listener.onError(get(parts,1));
                }
            }
        });
    }

    private void loadParagraph(String text) {
        this.paragraphText = text;
        this.targetChars   = text.toCharArray();
        this.charCorrect   = new boolean[targetChars.length];
        this.cursorIndex   = 0;
        this.totalKeystrokes = 0;
        this.mistakes      = 0;
        this.secondsElapsed = 0;
        this.secondsRemaining = durationSeconds;
        this.finishSent    = false;
        log("Paragraph loaded (" + targetChars.length + " characters).");
    }

    private void beginRace() {
        state = State.RACING;
        if (listener != null) listener.onStart(paragraphText);
        log("Race started! Type now!");

        // Race countdown timer (every 500ms)
        raceTimer = new Timeline(new KeyFrame(Duration.millis(500), e -> {
            secondsElapsed += 0.5;
            secondsRemaining = (int) Math.max(0, Math.ceil(durationSeconds - secondsElapsed));
            if (listener != null) {
                listener.onTimeTick(secondsRemaining, secondsElapsed);
                double gWpm = StringMatcher.calculateGrossWpm(totalKeystrokes, secondsElapsed);
                double nWpm = StringMatcher.calculateNetWpm(totalKeystrokes, mistakes, secondsElapsed);
                double acc  = StringMatcher.calculateAccuracy(totalKeystrokes, mistakes);
                listener.onStatsUpdated(gWpm, nWpm, acc, mistakes);
            }
            if (secondsRemaining <= 0 && !finishSent) {
                sendFinish();
            }
        }));
        raceTimer.setCycleCount(Timeline.INDEFINITE);
        raceTimer.play();

        // Broadcast progress to opponent every 2s
        progressBroadcastTimer = new Timeline(new KeyFrame(Duration.seconds(2), e -> {
            if (state == State.RACING && client.isConnected()) {
                double gWpm = StringMatcher.calculateGrossWpm(totalKeystrokes, secondsElapsed);
                double acc  = StringMatcher.calculateAccuracy(totalKeystrokes, mistakes);
                client.sendProgress(gWpm, acc);
            }
        }));
        progressBroadcastTimer.setCycleCount(Timeline.INDEFINITE);
        progressBroadcastTimer.play();
    }

    // ─── Called by UI on each keypress ────────────────────────────────────────
    public synchronized void processCharacter(char typed) {
        if (state != State.RACING || finishSent) return;
        if (cursorIndex >= targetChars.length) return;

        char expected = targetChars[cursorIndex];
        boolean correct = (expected == typed);

        totalKeystrokes++;
        if (correct) {
            charCorrect[cursorIndex] = true;
            SoundService.playKeyClick();
        } else {
            mistakes++;
            SoundService.playErrorBeep();
        }

        int idx = cursorIndex;
        cursorIndex++;

        if (listener != null) listener.onCharProcessed(idx, correct);

        // Paragraph complete?
        if (cursorIndex >= targetChars.length && !finishSent) {
            sendFinish();
        }
    }

    public synchronized void undoLastChar() {
        if (state != State.RACING || finishSent) return;
        if (cursorIndex <= 0) return;
        cursorIndex--;
        // We can't perfectly un-count a mistake without more bookkeeping,
        // so just move cursor back and mark as pending
        if (listener != null) listener.onCharProcessed(cursorIndex, true); // "re-open" that char
    }

    private void sendFinish() {
        if (finishSent) return;
        finishSent = true;
        state = State.FINISHED;
        stopTimers();

        double gWpm = StringMatcher.calculateGrossWpm(totalKeystrokes, secondsElapsed > 0 ? secondsElapsed : 1);
        double nWpm = StringMatcher.calculateNetWpm(totalKeystrokes, mistakes, secondsElapsed > 0 ? secondsElapsed : 1);
        double acc  = StringMatcher.calculateAccuracy(totalKeystrokes, mistakes);

        log(String.format("Your result: %.1f WPM, %.1f%% accuracy, %d mistakes", nWpm, acc, mistakes));
        client.sendFinished(nWpm, acc, mistakes, secondsElapsed);
    }

    private void stopTimers() {
        if (raceTimer != null)             { raceTimer.stop();             raceTimer = null; }
        if (progressBroadcastTimer != null) { progressBroadcastTimer.stop(); progressBroadcastTimer = null; }
    }

    public char[] getTargetChars() { return targetChars; }
    public int getCursorIndex()    { return cursorIndex; }
    public boolean[] getCharCorrect() { return charCorrect; }
    public int getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(int s) { this.durationSeconds = s; }

    private void log(String msg) {
        if (listener != null) Platform.runLater(() -> listener.onLog(msg));
    }

    private String get(String[] arr, int i) { return (arr.length > i && arr[i] != null) ? arr[i] : ""; }
    private double safeDouble(String s) { try { return Double.parseDouble(s); } catch (Exception e) { return 0.0; } }
    private int    safeInt(String s)    { try { return Integer.parseInt(s);    } catch (Exception e) { return 0;   } }
}

