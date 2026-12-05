package com.typingmaster.multiplayer;

import java.util.Base64;

/**
 * Protocol message framing for 1v1 online typing battles.
 * Format: COMMAND:field1:field2:field3...
 * Large strings like paragraph text are Base64 encoded to preserve newlines and spaces safely.
 */
public class MultiplayerMessage {

    public enum Type {
        HELLO,              // Client joins: HELLO:playerName
        HELLO_ACK,          // Server confirms: HELLO_ACK:hostName:roomTitle
        ROOM_DATA,          // Server syncs challenge: ROOM_DATA:title:duration:base64Text
        START_COUNTDOWN,    // Server ticks: START_COUNTDOWN:secondsLeft (3, 2, 1, 0)
        LIVE_PROGRESS,      // In-game live update: LIVE_PROGRESS:playerName:cursor:total:wpm:acc:errors
        PLAYER_FINISHED,    // Test completed: PLAYER_FINISHED:playerName:netWpm:grossWpm:acc:errors:time:score
        MATCH_RESULT,       // Final decision: MATCH_RESULT:winner:isDraw:hostWpm:hostAcc:hostScore:guestWpm:guestAcc:guestScore
        REMATCH_REQ,        // Request rematch: REMATCH_REQ:playerName
        CHAT_MSG,           // Quick reaction: CHAT_MSG:sender:text
        DISCONNECT          // Goodbye notice: DISCONNECT:reason
    }

    private final Type type;
    private final String[] payload;

    public MultiplayerMessage(Type type, String... payload) {
        this.type = type;
        this.payload = payload != null ? payload : new String[0];
    }

    public Type getType() {
        return type;
    }

    public String[] getPayload() {
        return payload;
    }

    public String get(int index) {
        if (index >= 0 && index < payload.length) {
            return payload[index];
        }
        return "";
    }

    public int getInt(int index, int defaultValue) {
        try {
            return Integer.parseInt(get(index));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public double getDouble(int index, double defaultValue) {
        try {
            return Double.parseDouble(get(index));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * Serializes message to a single line string ending with '\n'
     */
    public String serialize() {
        StringBuilder sb = new StringBuilder(type.name());
        for (String p : payload) {
            sb.append("\t");
            sb.append(p != null ? p.replace("\t", " ").replace("\n", " ") : "");
        }
        sb.append("\n");
        return sb.toString();
    }

    /**
     * Parses a line into a MultiplayerMessage
     */
    public static MultiplayerMessage parse(String line) {
        if (line == null) return null;
        String trimmed = line.trim();
        if (trimmed.isEmpty()) return null;

        String[] parts = trimmed.split("\t", -1);
        try {
            Type t = Type.valueOf(parts[0]);
            String[] payload = new String[parts.length - 1];
            System.arraycopy(parts, 1, payload, 0, payload.length);
            return new MultiplayerMessage(t, payload);
        } catch (Exception e) {
            return null;
        }
    }

    public static String encodeBase64(String text) {
        if (text == null) return "";
        return Base64.getEncoder().encodeToString(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static String decodeBase64(String b64) {
        if (b64 == null || b64.isEmpty()) return "";
        try {
            byte[] bytes = Base64.getDecoder().decode(b64);
            return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
