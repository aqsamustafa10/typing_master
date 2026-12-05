package com.typingmaster.multiplayer;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Random;

/**
 * Network Protocol for Typing Master Multiplayer.
 *
 * Message format: TYPE|payload\n
 * All messages are line-terminated UTF-8 strings.
 *
 * Message Types (Server → Client):
 *   WELCOME|PlayerName          - server tells client their assigned name
 *   OPPONENT|PlayerName         - server tells each side who opponent is
 *   PARAGRAPH|text              - both players receive same paragraph to type
 *   START|                      - countdown done, begin typing now
 *   OPPONENT_PROGRESS|wpm|acc   - live stats of opponent (sent every 2s)
 *   OPPONENT_FINISHED|wpm|acc|err|time  - opponent completed the test
 *   RESULT|winner|yourWpm|yourAcc|oppWpm|oppAcc - final verdict
 *   OPPONENT_LEFT|              - opponent disconnected
 *   ERROR|message               - something went wrong
 *
 * Message Types (Client → Server):
 *   JOIN|playerName             - client announces themselves
 *   PROGRESS|wpm|acc            - live stat update while typing
 *   FINISHED|wpm|acc|err|time   - final score when test completes
 *   CHAT|message                - optional chat message
 */
public class GameProtocol {

    public static final int DEFAULT_PORT = 7891;
    public static final String SEP = "|";

    // Server → Client
    public static final String MSG_WELCOME          = "WELCOME";
    public static final String MSG_OPPONENT         = "OPPONENT";
    public static final String MSG_PARAGRAPH        = "PARAGRAPH";
    public static final String MSG_START            = "START";
    public static final String MSG_OPPONENT_PROGRESS = "OPPONENT_PROGRESS";
    public static final String MSG_OPPONENT_FINISHED = "OPPONENT_FINISHED";
    public static final String MSG_RESULT           = "RESULT";
    public static final String MSG_OPPONENT_LEFT    = "OPPONENT_LEFT";
    public static final String MSG_COUNTDOWN        = "COUNTDOWN";
    public static final String MSG_ERROR            = "ERROR";

    // Client → Server
    public static final String MSG_JOIN             = "JOIN";
    public static final String MSG_PROGRESS         = "PROGRESS";
    public static final String MSG_FINISHED         = "FINISHED";
    public static final String MSG_CHAT             = "CHAT";

    /** Build a protocol message */
    public static String build(String type, String... parts) {
        StringBuilder sb = new StringBuilder(type);
        for (String p : parts) {
            sb.append(SEP).append(p != null ? p.replace("\n", " ").replace("|", "¦") : "");
        }
        sb.append("\n");
        return sb.toString();
    }

    /** Split a received line into [type, part1, part2, ...] */
    public static String[] parse(String line) {
        if (line == null) return new String[]{"ERROR", "null message"};
        return line.trim().split("\\|", -1);
    }

    /**
     * Encode host IPv4 + port into a guaranteed 8-character Base36 room code.
     * Packs 32-bit IPv4 + 8-bit port offset (port - 7800) into 40 bits:
     * max value = 2^40 - 1 = 1,099,511,627,775 < 36^8 (2,821,109,907,456),
     * so every IPv4 + port in [7800..8055] fits in exactly 8 Base36 characters.
     */
    public static String encodeRoomCode(String ip, int port) {
        try {
            String[] parts = ip.trim().split("\\.");
            if (parts.length != 4) return "00000000";
            long ipNum = 0;
            for (int i = 0; i < 4; i++) {
                long oct = Long.parseLong(parts[i].trim());
                if (oct < 0 || oct > 255) return "00000000";
                ipNum = (ipNum << 8) | oct;
            }
            int portOffset = port - 7800;
            if (portOffset < 0 || portOffset > 255) {
                portOffset = DEFAULT_PORT - 7800;
            }
            long combined = (ipNum << 8) | (portOffset & 0xFFL);
            String code = Long.toString(combined, 36).toUpperCase();
            while (code.length() < 8) code = "0" + code;
            return code;
        } catch (Exception e) {
            return "00000000";
        }
    }

    /**
     * Decode room code (8-char Base36 code, or direct IP / IP:port / localhost) back to {ip, port}.
     * Returns null if invalid.
     */
    public static String[] decodeRoomCode(String rawCode) {
        if (rawCode == null) return null;
        String code = rawCode.trim().replaceAll("\\s+", "");
        if (code.isEmpty()) return null;

        // Fallback: allow direct IP, IP:port, or localhost[:port]
        if (code.contains(".") || code.equalsIgnoreCase("localhost") || code.contains(":")) {
            try {
                String ipPart = code;
                int port = DEFAULT_PORT;
                if (code.contains(":")) {
                    String[] hp = code.split(":", 2);
                    ipPart = hp[0].trim();
                    port = Integer.parseInt(hp[1].trim());
                    if (port < 1 || port > 65535) return null;
                }
                if (ipPart.equalsIgnoreCase("localhost")) {
                    return new String[]{"127.0.0.1", String.valueOf(port)};
                }
                String[] octs = ipPart.split("\\.");
                if (octs.length == 4) {
                    for (String o : octs) {
                        int val = Integer.parseInt(o);
                        if (val < 0 || val > 255) return null;
                    }
                    return new String[]{ipPart, String.valueOf(port)};
                }
            } catch (Exception ignored) {
                return null;
            }
        }

        // Standard 8-character Base36 room code (ignore optional hyphens)
        String clean = code.replace("-", "").toUpperCase();
        if (clean.length() != 8) return null;

        try {
            long combined = Long.parseLong(clean, 36);
            int portOffset = (int) (combined & 0xFFL);
            long ipNum = (combined >>> 8) & 0xFFFFFFFFL;

            int oct1 = (int) ((ipNum >>> 24) & 0xFF);
            int oct2 = (int) ((ipNum >>> 16) & 0xFF);
            int oct3 = (int) ((ipNum >>> 8)  & 0xFF);
            int oct4 = (int) (ipNum          & 0xFF);
            int port = 7800 + portOffset;

            String ip = oct1 + "." + oct2 + "." + oct3 + "." + oct4;
            return new String[]{ip, String.valueOf(port)};
        } catch (Exception e) {
            return null;
        }
    }

    /** Get the best non-loopback IPv4 LAN address of this machine */
    public static String getLocalIP() {
        // 1. Ask OS routing table which local IP reaches the default gateway (works offline on LAN too)
        try (DatagramSocket s = new DatagramSocket()) {
            s.connect(InetAddress.getByName("8.8.8.8"), 53);
            InetAddress local = s.getLocalAddress();
            if (local instanceof Inet4Address && !local.isLoopbackAddress()
                    && !local.isLinkLocalAddress() && !"0.0.0.0".equals(local.getHostAddress())) {
                return local.getHostAddress();
            }
        } catch (Exception ignored) {}

        // 2. Fallback: scan physical network interfaces, skipping virtual adapters
        try {
            var ifaces = NetworkInterface.getNetworkInterfaces();
            String privateFallback = null;
            String anyFallback = null;
            while (ifaces != null && ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (ni.isLoopback() || !ni.isUp() || ni.isVirtual()) continue;
                String name = (ni.getDisplayName() + " " + ni.getName()).toLowerCase();
                boolean looksVirtual = name.contains("virtual") || name.contains("vmware")
                        || name.contains("vbox") || name.contains("hyper-v")
                        || name.contains("vethernet") || name.contains("wsl")
                        || name.contains("docker") || name.contains("loopback");
                if (looksVirtual) continue;

                var addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress() && !a.isLinkLocalAddress()) {
                        String ip = a.getHostAddress();
                        if (ip.startsWith("192.168.") || ip.startsWith("10.")) {
                            privateFallback = ip;
                        } else if (anyFallback == null) {
                            anyFallback = ip;
                        }
                    }
                }
            }
            if (privateFallback != null) return privateFallback;
            if (anyFallback != null) return anyFallback;
        } catch (Exception ignored) {}

        return "127.0.0.1";
    }
}

