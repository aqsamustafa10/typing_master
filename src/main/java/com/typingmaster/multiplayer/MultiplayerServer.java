package com.typingmaster.multiplayer;

import com.typingmaster.model.TypingChallenge;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Socket Server embedded in the Host's application.
 * Manages the 1v1 multiplayer typing challenge session.
 */
public class MultiplayerServer {

    public interface ServerEventListener {
        void onServerStarted(String roomCode, String ip, int port);
        void onGuestConnected(String guestName);
        void onCountdownTick(int count);
        void onGameStarted();
        void onGuestProgress(BattlePlayerStats stats);
        void onGuestFinished(BattlePlayerStats stats);
        void onMatchEnded(String winner, boolean isDraw, BattlePlayerStats hostStats, BattlePlayerStats guestStats);
        void onGuestDisconnected();
        void onError(String errorMessage);
    }

    private final String hostPlayerName;
    private final TypingChallenge challenge;
    private final int port;
    private ServerEventListener listener;

    private ServerSocket serverSocket;
    private Socket guestSocket;
    private BufferedReader in;
    private PrintWriter out;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final BattlePlayerStats hostStats;
    private final BattlePlayerStats guestStats;

    private String roomCode;

    public MultiplayerServer(String hostPlayerName, TypingChallenge challenge, int port) {
        this.hostPlayerName = hostPlayerName != null && !hostPlayerName.trim().isEmpty() ? hostPlayerName.trim() : "Host Player";
        this.challenge = challenge;
        this.port = port;
        this.hostStats = new BattlePlayerStats(this.hostPlayerName, true);
        this.guestStats = new BattlePlayerStats("Waiting...", false);
    }

    public void setListener(ServerEventListener listener) {
        this.listener = listener;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public void startServer() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(port);
                running.set(true);

                String lanIp = RoomCodeCodec.getLocalLanIp();
                roomCode = RoomCodeCodec.generateRoomCode(lanIp, port);

                if (listener != null) {
                    listener.onServerStarted(roomCode, lanIp, port);
                }

                // Wait for Guest player to connect
                guestSocket = serverSocket.accept();
                guestSocket.setTcpNoDelay(true);

                in = new BufferedReader(new InputStreamReader(guestSocket.getInputStream(), StandardCharsets.UTF_8));
                out = new PrintWriter(guestSocket.getOutputStream(), true, StandardCharsets.UTF_8);

                // Listen for guest messages loop
                String line;
                while (running.get() && (line = in.readLine()) != null) {
                    MultiplayerMessage msg = MultiplayerMessage.parse(line);
                    if (msg != null) {
                        handleGuestMessage(msg);
                    }
                }
            } catch (Exception e) {
                if (running.get() && listener != null) {
                    listener.onError("Server error: " + e.getMessage());
                }
            } finally {
                stopServer();
            }
        }, "MultiplayerServer-Thread").start();
    }

    private void handleGuestMessage(MultiplayerMessage msg) {
        switch (msg.getType()) {
            case HELLO -> {
                String guestName = msg.get(0);
                if (guestName == null || guestName.trim().isEmpty()) {
                    guestName = "Guest Player";
                }
                guestStats.setPlayerName(guestName);

                // Send HELLO_ACK
                sendMessage(new MultiplayerMessage(MultiplayerMessage.Type.HELLO_ACK, hostPlayerName, challenge.getTitle()));

                // Send ROOM_DATA (synchronized challenge paragraph)
                String encodedText = MultiplayerMessage.encodeBase64(challenge.getText());
                sendMessage(new MultiplayerMessage(
                        MultiplayerMessage.Type.ROOM_DATA,
                        challenge.getTitle(),
                        String.valueOf(challenge.getDefaultDurationSeconds()),
                        encodedText
                ));

                if (listener != null) {
                    listener.onGuestConnected(guestName);
                }

                // Automatically trigger countdown
                triggerCountdown();
            }
            case LIVE_PROGRESS -> {
                // LIVE_PROGRESS:guestName:cursor:total:wpm:acc:errors
                int cursor = msg.getInt(1, 0);
                int total = msg.getInt(2, 1);
                double grossWpm = msg.getDouble(3, 0);
                double netWpm = msg.getDouble(4, 0);
                double acc = msg.getDouble(5, 100);
                int errors = msg.getInt(6, 0);

                guestStats.updateProgress(cursor, total, grossWpm, netWpm, acc, errors);
                if (listener != null) {
                    listener.onGuestProgress(guestStats);
                }
            }
            case PLAYER_FINISHED -> {
                // PLAYER_FINISHED:guestName:netWpm:grossWpm:acc:errors:time:score
                double netWpm = msg.getDouble(1, 0);
                double grossWpm = msg.getDouble(2, 0);
                double acc = msg.getDouble(3, 100);
                int errors = msg.getInt(4, 0);
                double time = msg.getDouble(5, 60);
                int score = msg.getInt(6, 0);

                guestStats.setFinished(netWpm, grossWpm, acc, errors, time, score);
                if (listener != null) {
                    listener.onGuestFinished(guestStats);
                }

                checkMatchEvaluation();
            }
            case REMATCH_REQ -> {
                // Reset stats and trigger countdown again
                hostStats.updateProgress(0, challenge.getText().length(), 0, 0, 100, 0);
                guestStats.updateProgress(0, challenge.getText().length(), 0, 0, 100, 0);
                triggerCountdown();
            }
            case DISCONNECT -> {
                if (listener != null) {
                    listener.onGuestDisconnected();
                }
            }
        }
    }

    /**
     * Ticks down 3, 2, 1, 0 and begins battle
     */
    public void triggerCountdown() {
        new Thread(() -> {
            try {
                for (int count = 3; count >= 0; count--) {
                    sendMessage(new MultiplayerMessage(MultiplayerMessage.Type.START_COUNTDOWN, String.valueOf(count)));
                    if (listener != null) {
                        final int c = count;
                        listener.onCountdownTick(c);
                    }
                    Thread.sleep(1000);
                }
                if (listener != null) {
                    listener.onGameStarted();
                }
            } catch (InterruptedException ignored) {}
        }, "Countdown-Thread").start();
    }

    /**
     * Broadcasts the host's live progress to the guest
     */
    public void broadcastHostProgress(int cursorIndex, int totalChars, double grossWpm, double netWpm, double accuracy, int errors) {
        hostStats.updateProgress(cursorIndex, totalChars, grossWpm, netWpm, accuracy, errors);
        sendMessage(new MultiplayerMessage(
                MultiplayerMessage.Type.LIVE_PROGRESS,
                hostPlayerName,
                String.valueOf(cursorIndex),
                String.valueOf(totalChars),
                String.format("%.1f", grossWpm),
                String.format("%.1f", netWpm),
                String.format("%.1f", accuracy),
                String.valueOf(errors)
        ));
    }

    /**
     * Host finished the test
     */
    public void markHostFinished(double netWpm, double grossWpm, double accuracy, int errors, double timeElapsed, int score) {
        hostStats.setFinished(netWpm, grossWpm, accuracy, errors, timeElapsed, score);
        sendMessage(new MultiplayerMessage(
                MultiplayerMessage.Type.PLAYER_FINISHED,
                hostPlayerName,
                String.format("%.1f", netWpm),
                String.format("%.1f", grossWpm),
                String.format("%.1f", accuracy),
                String.valueOf(errors),
                String.format("%.1f", timeElapsed),
                String.valueOf(score)
        ));
        checkMatchEvaluation();
    }

    /**
     * When both players have completed or time has ended, calculate the winner!
     */
    private synchronized void checkMatchEvaluation() {
        if (hostStats.isFinished() && guestStats.isFinished()) {
            String winner;
            boolean isDraw = false;

            if (hostStats.getScore() > guestStats.getScore()) {
                winner = hostStats.getPlayerName();
            } else if (guestStats.getScore() > hostStats.getScore()) {
                winner = guestStats.getPlayerName();
            } else {
                // Secondary check: Net WPM
                if (hostStats.getNetWpm() > guestStats.getNetWpm()) {
                    winner = hostStats.getPlayerName();
                } else if (guestStats.getNetWpm() > hostStats.getNetWpm()) {
                    winner = guestStats.getPlayerName();
                } else {
                    isDraw = true;
                    winner = "Draw! Both players matched perfectly";
                }
            }

            // Send MATCH_RESULT:winner:isDraw:hostWpm:hostAcc:hostScore:guestWpm:guestAcc:guestScore
            sendMessage(new MultiplayerMessage(
                    MultiplayerMessage.Type.MATCH_RESULT,
                    winner,
                    String.valueOf(isDraw),
                    String.format("%.1f", hostStats.getNetWpm()),
                    String.format("%.1f", hostStats.getAccuracy()),
                    String.valueOf(hostStats.getScore()),
                    String.format("%.1f", guestStats.getNetWpm()),
                    String.format("%.1f", guestStats.getAccuracy()),
                    String.valueOf(guestStats.getScore())
            ));

            if (listener != null) {
                listener.onMatchEnded(winner, isDraw, hostStats, guestStats);
            }
        }
    }

    public synchronized void sendMessage(MultiplayerMessage msg) {
        if (out != null && running.get()) {
            out.print(msg.serialize());
            out.flush();
        }
    }

    public void stopServer() {
        if (running.compareAndSet(true, false)) {
            try {
                if (out != null) {
                    out.print(new MultiplayerMessage(MultiplayerMessage.Type.DISCONNECT, "Server stopped").serialize());
                    out.flush();
                }
                if (guestSocket != null && !guestSocket.isClosed()) guestSocket.close();
                if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close();
            } catch (Exception ignored) {}
        }
    }

    public BattlePlayerStats getHostStats() {
        return hostStats;
    }

    public BattlePlayerStats getGuestStats() {
        return guestStats;
    }

    public boolean isGuestConnected() {
        return guestSocket != null && guestSocket.isConnected() && !guestSocket.isClosed();
    }
}
