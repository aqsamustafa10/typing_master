package com.typingmaster.multiplayer;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

/**
 * Handles generating and parsing Room Codes for 1v1 online matches.
 *
 * Supports:
 * 1. Compact Alphanumeric Room Codes (e.g. "TM-C0A8010F-9876")
 * 2. Short hexadecimal IP/Port codes (e.g. "C0A8010F-9876")
 * 3. Direct IP addresses (e.g. "192.168.1.15:9876" or "192.168.1.15")
 * 4. Localhost ("localhost:9876" or "127.0.0.1") for same-PC testing!
 */
public class RoomCodeCodec {

    public static final int DEFAULT_PORT = 9876;

    public static class HostInfo {
        private final String ip;
        private final int port;

        public HostInfo(String ip, int port) {
            this.ip = ip;
            this.port = port;
        }

        public String getIp() {
            return ip;
        }

        public int getPort() {
            return port;
        }

        @Override
        public String toString() {
            return ip + ":" + port;
        }
    }

    /**
     * Generates a friendly Room Code from IP and Port.
     * E.g. "TM-C0A8010F-9876" or "TM-7F000001-9876"
     */
    public static String generateRoomCode(String ip, int port) {
        try {
            byte[] bytes = InetAddress.getByName(ip).getAddress();
            StringBuilder hexIp = new StringBuilder();
            for (byte b : bytes) {
                hexIp.append(String.format("%02X", b));
            }
            return "TM-" + hexIp + "-" + port;
        } catch (Exception e) {
            return "TM-" + ip.replace(".", "_") + "-" + port;
        }
    }

    /**
     * Decodes any entered room code or IP address into HostInfo(ip, port).
     */
    public static HostInfo parseRoomCode(String code) {
        if (code == null) return null;
        String clean = code.trim();
        if (clean.isEmpty()) return null;

        // Strip prefix "TM-" if present
        if (clean.toUpperCase().startsWith("TM-")) {
            clean = clean.substring(3);
        }

        // Case 1: Format Hex-Port e.g. "C0A8010F-9876"
        if (clean.contains("-")) {
            String[] parts = clean.split("-");
            if (parts.length >= 2) {
                String ipPart = parts[0];
                int port = parsePort(parts[1], DEFAULT_PORT);

                if (ipPart.length() == 8) {
                    try {
                        int o1 = Integer.parseInt(ipPart.substring(0, 2), 16);
                        int o2 = Integer.parseInt(ipPart.substring(2, 4), 16);
                        int o3 = Integer.parseInt(ipPart.substring(4, 6), 16);
                        int o4 = Integer.parseInt(ipPart.substring(6, 8), 16);
                        String ip = o1 + "." + o2 + "." + o3 + "." + o4;
                        return new HostInfo(ip, port);
                    } catch (Exception ignored) {}
                } else if (ipPart.contains("_")) {
                    String ip = ipPart.replace("_", ".");
                    return new HostInfo(ip, port);
                }
            }
        }

        // Case 2: Standard IP:Port (e.g. "192.168.1.15:9876" or "localhost:9876")
        if (clean.contains(":")) {
            String[] parts = clean.split(":");
            String ip = parts[0];
            int port = parsePort(parts[1], DEFAULT_PORT);
            return new HostInfo(ip, port);
        }

        // Case 3: Just IP or "localhost" with default port
        return new HostInfo(clean, DEFAULT_PORT);
    }

    private static int parsePort(String portStr, int defaultPort) {
        try {
            return Integer.parseInt(portStr.trim());
        } catch (Exception e) {
            return defaultPort;
        }
    }

    /**
     * Detects the local LAN IP address of this machine (e.g., 192.168.x.x or 10.x.x.x).
     */
    public static String getLocalLanIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;

                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (!addr.isLoopbackAddress() && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
            // Fallback to local host address
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }
}
