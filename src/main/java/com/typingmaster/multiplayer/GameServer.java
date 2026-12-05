package com.typingmaster.multiplayer;

import com.typingmaster.util.PresetChallenges;
import com.typingmaster.model.TypingChallenge;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * GameServer – runs on the HOST's machine.
 *
 * Flow:
 *  1. Host starts server → gets room code.
 *  2. Guest connects → both players receive PARAGRAPH + COUNTDOWN → START.
 *  3. During play each player sends PROGRESS updates; server relays to opponent.
 *  4. When a player sends FINISHED, server waits for both, then broadcasts RESULT.
 */
public class GameServer {

    private ServerSocket serverSocket;
    private int port;
    private final String hostName;
    private final String paragraphText;

    private volatile ClientHandler hostHandler;
    private volatile ClientHandler guestHandler;
    private volatile boolean gameStarted = false;
    private volatile boolean running = false;

    // Finished scores: slot 0 = host, slot 1 = guest
    private final String[] wpm  = new String[2];
    private final String[] acc  = new String[2];
    private final String[] err  = new String[2];
    private final String[] time = new String[2];
    private final boolean[] finished = new boolean[2];

    // Callback to update the UI on the host side
    private Consumer<String> eventCallback;

    public GameServer(String hostName, String paragraphText) {
        this.hostName = hostName;
        this.paragraphText = paragraphText;
        this.port = GameProtocol.DEFAULT_PORT;
    }

    /** Callback receives human-readable status strings for the UI log */
    public void setEventCallback(Consumer<String> cb) {
        this.eventCallback = cb;
    }

    public int getPort() {
        return port;
    }

    public void start() throws IOException {
        IOException lastEx = null;
        for (int candidate = GameProtocol.DEFAULT_PORT; candidate <= 7999; candidate++) {
            ServerSocket ss = new ServerSocket();
            try {
                ss.setReuseAddress(true);
                ss.bind(new InetSocketAddress(candidate));
                serverSocket = ss;
                this.port = candidate;
                break;
            } catch (IOException ex) {
                lastEx = ex;
                try { ss.close(); } catch (IOException ignored) {}
            }
        }
        if (serverSocket == null) {
            throw (lastEx != null) ? lastEx : new IOException("No free port available in 7891-7999");
        }
        running = true;
        emit("Server started on port " + port);

        Thread acceptThread = new Thread(this::acceptLoop, "GameServer-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptLoop() {
        // Accept at most 2 connections: host mirror + guest
        int accepted = 0;
        while (running && accepted < 2) {
            try {
                Socket s = serverSocket.accept();
                s.setTcpNoDelay(true);
                s.setSoTimeout(0);
                int slot = accepted++;
                ClientHandler h = new ClientHandler(s, slot);
                if (slot == 0) hostHandler = h;
                else           guestHandler = h;
                Thread clientThread = new Thread(h, "GameServer-client-" + slot);
                clientThread.setDaemon(true);
                clientThread.start();
                emit("Player " + (slot + 1) + " connected from " + s.getInetAddress().getHostAddress());
            } catch (IOException e) {
                if (running) emit("Accept error: " + e.getMessage());
            }
        }
    }

    private synchronized void playerJoined(int slot, String name) {
        emit(name + " joined as Player " + (slot + 1));
        // Both connected?
        if (hostHandler != null && guestHandler != null
                && hostHandler.name != null && guestHandler.name != null) {
            startMatch();
        }
    }

    private void startMatch() {
        gameStarted = true;
        emit("Both players connected! Starting countdown...");

        String h = hostHandler.name;
        String g = guestHandler.name;

        // Tell each player their opponent's name
        hostHandler.send(GameProtocol.build(GameProtocol.MSG_OPPONENT, g));
        guestHandler.send(GameProtocol.build(GameProtocol.MSG_OPPONENT, h));

        // Send the same paragraph to both
        hostHandler.send(GameProtocol.build(GameProtocol.MSG_PARAGRAPH, paragraphText));
        guestHandler.send(GameProtocol.build(GameProtocol.MSG_PARAGRAPH, paragraphText));

        // Countdown 3..2..1 then START
        new Thread(() -> {
            for (int i = 3; i >= 1; i--) {
                broadcast(GameProtocol.build(GameProtocol.MSG_COUNTDOWN, String.valueOf(i)));
                try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            }
            broadcast(GameProtocol.build(GameProtocol.MSG_START, ""));
            emit("Match started! Both players typing...");
        }, "GameServer-countdown").start();
    }

    private synchronized void playerFinished(int slot, String w, String a, String e, String t) {
        wpm[slot] = w; acc[slot] = a; err[slot] = e; time[slot] = t;
        finished[slot] = true;
        emit("Player " + (slot+1) + " finished: " + w + " WPM, " + a + "% accuracy");

        // Relay to opponent
        String finMsg = GameProtocol.build(GameProtocol.MSG_OPPONENT_FINISHED, w, a, e, t);
        if (slot == 0 && guestHandler != null) guestHandler.send(finMsg);
        if (slot == 1 && hostHandler != null)  hostHandler.send(finMsg);

        if (finished[0] && finished[1]) {
            announceResult();
        }
    }

    private void announceResult() {
        double wpm0 = safeDouble(wpm[0]);
        double wpm1 = safeDouble(wpm[1]);
        double acc0 = safeDouble(acc[0]);
        double acc1 = safeDouble(acc[1]);

        // Score = NetWPM * (accuracy/100)
        double score0 = wpm0 * (acc0 / 100.0);
        double score1 = wpm1 * (acc1 / 100.0);

        String winner;
        if (Math.abs(score0 - score1) < 0.5) {
            winner = "DRAW";
        } else if (score0 > score1) {
            winner = hostHandler.name;
        } else {
            winner = guestHandler.name;
        }

        emit("Winner: " + winner + " (Score0=" + String.format("%.1f", score0) + " Score1=" + String.format("%.1f", score1) + ")");

        // Send RESULT to each: RESULT|winner|yourWpm|yourAcc|oppWpm|oppAcc
        hostHandler.send(GameProtocol.build(GameProtocol.MSG_RESULT,
                winner, wpm[0], acc[0], wpm[1], acc[1]));
        guestHandler.send(GameProtocol.build(GameProtocol.MSG_RESULT,
                winner, wpm[1], acc[1], wpm[0], acc[0]));
    }

    private void playerLeft(int slot) {
        emit("Player " + (slot + 1) + " disconnected.");
        if (slot == 0 && guestHandler != null) {
            guestHandler.send(GameProtocol.build(GameProtocol.MSG_OPPONENT_LEFT, ""));
        }
        if (slot == 1 && hostHandler != null) {
            hostHandler.send(GameProtocol.build(GameProtocol.MSG_OPPONENT_LEFT, ""));
        }
    }

    private void broadcast(String msg) {
        if (hostHandler != null)  hostHandler.send(msg);
        if (guestHandler != null) guestHandler.send(msg);
    }

    private void emit(String msg) {
        if (eventCallback != null) eventCallback.accept(msg);
    }

    public void stop() {
        running = false;
        try { if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close(); } catch (IOException ignored) {}
        if (hostHandler != null)  hostHandler.close();
        if (guestHandler != null) guestHandler.close();
    }

    /** Alias for stop() — called from UI cleanup */
    public void shutdown() { stop(); }

    private double safeDouble(String s) {
        try { return Double.parseDouble(s); } catch (Exception e) { return 0.0; }
    }

    // ─────────────────────────────────────────────────
    class ClientHandler implements Runnable {
        final Socket socket;
        final int slot;
        volatile String name;
        private PrintWriter out;

        ClientHandler(Socket s, int slot) throws IOException {
            this.socket = s;
            this.slot   = slot;
            this.out    = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), "UTF-8"), true);
        }

        void send(String msg) {
            if (out != null && !socket.isClosed()) {
                out.print(msg);
                out.flush();
            }
        }

        void close() {
            try { if (!socket.isClosed()) socket.close(); } catch (IOException ignored) {}
        }

        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    handleMessage(line);
                }
            } catch (IOException e) {
                // connection lost
            } finally {
                playerLeft(slot);
                close();
            }
        }

        private void handleMessage(String line) {
            String[] parts = GameProtocol.parse(line);
            switch (parts[0]) {
                case GameProtocol.MSG_JOIN -> {
                    name = parts.length > 1 ? parts[1] : "Player " + (slot + 1);
                    send(GameProtocol.build(GameProtocol.MSG_WELCOME, name));
                    playerJoined(slot, name);
                }
                case GameProtocol.MSG_PROGRESS -> {
                    // Relay live stats to opponent
                    String relayed = GameProtocol.build(GameProtocol.MSG_OPPONENT_PROGRESS,
                            parts.length > 1 ? parts[1] : "0",
                            parts.length > 2 ? parts[2] : "100");
                    if (slot == 0 && guestHandler != null) guestHandler.send(relayed);
                    if (slot == 1 && hostHandler  != null)  hostHandler.send(relayed);
                }
                case GameProtocol.MSG_FINISHED -> {
                    playerFinished(slot,
                            parts.length > 1 ? parts[1] : "0",
                            parts.length > 2 ? parts[2] : "100",
                            parts.length > 3 ? parts[3] : "0",
                            parts.length > 4 ? parts[4] : "60");
                }
                case GameProtocol.MSG_CHAT -> {
                    String chatMsg = GameProtocol.build(GameProtocol.MSG_CHAT,
                            name + ": " + (parts.length > 1 ? parts[1] : ""));
                    broadcast(chatMsg);
                }
            }
        }
    }
}
