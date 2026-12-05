package com.typingmaster.multiplayer;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Socket Client embedded in the Guest's application.
 * Connects to the Host via the Room Code.
 */
public class MultiplayerClient {

    public interface ClientEventListener {
        void onConnectedToHost(String hostName, String roomTitle);
        void onChallengeReceived(String title, int duration, String paragraphText);
        void onCountdownTick(int count);
        void onGameStarted();
        void onHostProgress(BattlePlayerStats hostStats);
        void onHostFinished(BattlePlayerStats hostStats);
        void onMatchEnded(String winner, boolean isDraw, BattlePlayerStats myStats, BattlePlayerStats opponentStats);
        void onHostDisconnected();
        void onError(String errorMessage);
    }

    private final String guestPlayerName;
    private final String roomCode;
    private ClientEventListener listener;

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private final AtomicBoolean running = new AtomicBoolean(false);

    private final BattlePlayerStats myStats;
    private final BattlePlayerStats opponentStats;

    public MultiplayerClient(String guestPlayerName, String roomCode) {
        this.guestPlayerName = guestPlayerName != null && !guestPlayerName.trim().isEmpty() ? guestPlayerName.trim() : "Guest Player";
        this.roomCode = roomCode;
        this.myStats = new BattlePlayerStats(this.guestPlayerName, false);
        this.opponentStats = new BattlePlayerStats("Host Player", true);
    }

    public void setListener(ClientEventListener listener) {
        this.listener = listener;
    }

    public void connect() {
        new Thread(() -> {
            try {
                RoomCodeCodec.HostInfo info = RoomCodeCodec.parseRoomCode(roomCode);
                if (info == null) {
                    if (listener != null) {
                        listener.onError("Invalid Room Code format: " + roomCode);
                    }
                    return;
                }

                socket = new Socket(info.getIp(), info.getPort());
                socket.setTcpNoDelay(true);
                running.set(true);

                in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);

                // Send HELLO
                sendMessage(new MultiplayerMessage(MultiplayerMessage.Type.HELLO, guestPlayerName));

                // Listen loop
                String line;
                while (running.get() && (line = in.readLine()) != null) {
                    MultiplayerMessage msg = MultiplayerMessage.parse(line);
                    if (msg != null) {
                        handleServerMessage(msg);
                    }
                }
            } catch (Exception e) {
                if (running.get() && listener != null) {
                    listener.onError("Connection failed: " + e.getMessage());
                }
            } finally {
                disconnect();
            }
        }, "MultiplayerClient-Thread").start();
    }

    private void handleServerMessage(MultiplayerMessage msg) {
        switch (msg.getType()) {
            case HELLO_ACK -> {
                String hostName = msg.get(0);
                String roomTitle = msg.get(1);
                opponentStats.setPlayerName(hostName);
                if (listener != null) {
                    listener.onConnectedToHost(hostName, roomTitle);
                }
            }
            case ROOM_DATA -> {
                String title = msg.get(0);
                int duration = msg.getInt(1, 60);
                String decodedText = MultiplayerMessage.decodeBase64(msg.get(2));

                if (listener != null) {
                    listener.onChallengeReceived(title, duration, decodedText);
                }
            }
            case START_COUNTDOWN -> {
                int count = msg.getInt(0, 0);
                if (listener != null) {
                    listener.onCountdownTick(count);
                    if (count == 0) {
                        listener.onGameStarted();
                    }
                }
            }
            case LIVE_PROGRESS -> {
                int cursor = msg.getInt(1, 0);
                int total = msg.getInt(2, 1);
                double grossWpm = msg.getDouble(3, 0);
                double netWpm = msg.getDouble(4, 0);
                double acc = msg.getDouble(5, 100);
                int errors = msg.getInt(6, 0);

                opponentStats.updateProgress(cursor, total, grossWpm, netWpm, acc, errors);
                if (listener != null) {
                    listener.onHostProgress(opponentStats);
                }
            }
            case PLAYER_FINISHED -> {
                double netWpm = msg.getDouble(1, 0);
                double grossWpm = msg.getDouble(2, 0);
                double acc = msg.getDouble(3, 100);
                int errors = msg.getInt(4, 0);
                double time = msg.getDouble(5, 60);
                int score = msg.getInt(6, 0);

                opponentStats.setFinished(netWpm, grossWpm, acc, errors, time, score);
                if (listener != null) {
                    listener.onHostFinished(opponentStats);
                }
            }
            case MATCH_RESULT -> {
                String winner = msg.get(0);
                boolean isDraw = Boolean.parseBoolean(msg.get(1));
                // hostWpm, hostAcc, hostScore, guestWpm, guestAcc, guestScore
                double hostWpm = msg.getDouble(2, 0);
                double hostAcc = msg.getDouble(3, 100);
                int hostScore = msg.getInt(4, 0);

                double guestWpm = msg.getDouble(5, 0);
                double guestAcc = msg.getDouble(6, 100);
                int guestScore = msg.getInt(7, 0);

                opponentStats.setFinished(hostWpm, hostWpm, hostAcc, 0, 60, hostScore);
                myStats.setFinished(guestWpm, guestWpm, guestAcc, 0, 60, guestScore);

                if (listener != null) {
                    listener.onMatchEnded(winner, isDraw, myStats, opponentStats);
                }
            }
            case DISCONNECT -> {
                if (listener != null) {
                    listener.onHostDisconnected();
                }
            }
        }
    }

    public void broadcastMyProgress(int cursorIndex, int totalChars, double grossWpm, double netWpm, double accuracy, int errors) {
        myStats.updateProgress(cursorIndex, totalChars, grossWpm, netWpm, accuracy, errors);
        sendMessage(new MultiplayerMessage(
                MultiplayerMessage.Type.LIVE_PROGRESS,
                guestPlayerName,
                String.valueOf(cursorIndex),
                String.valueOf(totalChars),
                String.format("%.1f", grossWpm),
                String.format("%.1f", netWpm),
                String.format("%.1f", accuracy),
                String.valueOf(errors)
        ));
    }

    public void markFinished(double netWpm, double grossWpm, double accuracy, int errors, double timeElapsed, int score) {
        myStats.setFinished(netWpm, grossWpm, accuracy, errors, timeElapsed, score);
        sendMessage(new MultiplayerMessage(
                MultiplayerMessage.Type.PLAYER_FINISHED,
                guestPlayerName,
                String.format("%.1f", netWpm),
                String.format("%.1f", grossWpm),
                String.format("%.1f", accuracy),
                String.valueOf(errors),
                String.format("%.1f", timeElapsed),
                String.valueOf(score)
        ));
    }

    public void requestRematch() {
        sendMessage(new MultiplayerMessage(MultiplayerMessage.Type.REMATCH_REQ, guestPlayerName));
    }

    public synchronized void sendMessage(MultiplayerMessage msg) {
        if (out != null && running.get()) {
            out.print(msg.serialize());
            out.flush();
        }
    }

    public void disconnect() {
        if (running.compareAndSet(true, false)) {
            try {
                if (out != null) {
                    out.print(new MultiplayerMessage(MultiplayerMessage.Type.DISCONNECT, "Client disconnected").serialize());
                    out.flush();
                }
                if (socket != null && !socket.isClosed()) socket.close();
            } catch (Exception ignored) {}
        }
    }

    public BattlePlayerStats getMyStats() {
        return myStats;
    }

    public BattlePlayerStats getOpponentStats() {
        return opponentStats;
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }
}
