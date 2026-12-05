package com.typingmaster.multiplayer;

import java.io.*;
import java.net.*;
import java.util.function.Consumer;

/**
 * GameClient – runs on BOTH sides (host mirror + guest).
 * The host also connects to their own server as slot-0.
 *
 * Receives parsed events via Consumer<String[]> callback.
 */
public class GameClient {

    private Socket socket;
    private PrintWriter out;
    private volatile boolean connected = false;

    private Consumer<String[]> onMessage;
    private Consumer<String>   onError;

    public void setOnMessage(Consumer<String[]> handler) { this.onMessage = handler; }
    public void setOnError(Consumer<String> handler)     { this.onError   = handler; }

    public boolean isConnected() { return connected; }

    /** Connect to host at ip:port and announce playerName */
    public void connect(String ip, int port, String playerName) throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(ip, port), 5000);
        socket.setTcpNoDelay(true);
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        connected = true;

        // Start listener thread
        Thread t = new Thread(() -> listenLoop(playerName), "GameClient-listener");
        t.setDaemon(true);
        t.start();

        // Announce ourselves
        send(GameProtocol.build(GameProtocol.MSG_JOIN, playerName));
    }

    private void listenLoop(String playerName) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (onMessage != null) {
                    onMessage.accept(GameProtocol.parse(line));
                }
            }
        } catch (IOException e) {
            if (connected && onError != null) {
                onError.accept("Connection lost: " + e.getMessage());
            }
        } finally {
            connected = false;
        }
    }

    /** Send a raw protocol message */
    public void send(String msg) {
        if (out != null && connected) {
            out.print(msg);
            out.flush();
        }
    }

    /** Convenience: send live progress update */
    public void sendProgress(double wpm, double accuracy) {
        send(GameProtocol.build(GameProtocol.MSG_PROGRESS,
                String.format("%.1f", wpm),
                String.format("%.1f", accuracy)));
    }

    /** Convenience: send final test result */
    public void sendFinished(double wpm, double accuracy, int errors, double timeSeconds) {
        send(GameProtocol.build(GameProtocol.MSG_FINISHED,
                String.format("%.1f", wpm),
                String.format("%.1f", accuracy),
                String.valueOf(errors),
                String.format("%.1f", timeSeconds)));
    }

    /** Convenience: send chat */
    public void sendChat(String text) {
        send(GameProtocol.build(GameProtocol.MSG_CHAT, text));
    }

    public void disconnect() {
        connected = false;
        try { if (socket != null && !socket.isClosed()) socket.close(); } catch (IOException ignored) {}
    }
}

