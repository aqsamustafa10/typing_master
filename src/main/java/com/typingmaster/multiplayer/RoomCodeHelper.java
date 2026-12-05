package com.typingmaster.multiplayer;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

/**
 * Utility to encode and decode IP:Port into a user-friendly Room Code
 * and detect the machine's local LAN IP.
 *
 * Supported Code Formats:
 * 1. Friendly code: "TM-C0A80105-2694" (Hex encoded IP and port)
 * 2. Short code: "192.168.1.5:9876" (Direct IP and port)
 * 3. Localhost: "localhost:9876" or "127.0.0.1:9876"
 */
public class RoomCodeHelper {

    public static final int DEFAULT_PORT = 9876;

    /**
     * Finds the machine's primary local LAN IPv4 address (e.g. 192.168.x.x or 10.x.x.x)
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
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip;
                        }
                    }
                }
            }
            // Fallback
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    /**
     * Encodes IP and port into a clean, easy-to-share Room Code.
     * Example: 192.168.1.5:9876 -> "TM-192.168.1.5" or Hex "TM-C0A80105-2694"
     */
    public static String generateRoomCode(String ip, int port) {
        try {
            String[] parts = ip.split("\\.");
            if (parts.length == 4) {
                long ipNum = (Long.parseLong(parts[0]) << 24)
                           | (Long.parseLong(parts[1]) << 16)
                           | (Long.parseLong(parts[2]) << 8)
                           | (Long.parseLong(parts[3]));
                String hexIp = String.format("%08X", ipNum);
                String hexPort = String.format("%04X", port);
                return "TM-" + hexIp + "-" + hexPort;
            }
        } catch (Exception ignored) {}
        return ip + ":" + port;
    }

    /**
     * Decodes any Room Code (Hex format, Direct IP:Port, or localhost) into [host, port].
     * Returns null if invalid.
     */
    public static String[] decodeRoomCode(String input) {
        if (input == null) return null;
        String trimmed = input.trim();

        // 1. Check if hex room code: "TM-XXXXXXXX-YYYY"
        if (trimmed.toUpperCase().startsWith("TM-")) {
            String clean = trimmed.substring(3).trim();
            String[] parts = clean.split("-");
            if (parts.length == 2) {
                try {
                    long ipNum = Long.parseLong(parts[0], 16);
                    int port = Integer.parseInt(parts[1], 16);
                    String ip = ((ipNum >> 24) & 0xFF) + "." +
                                ((ipNum >> 16) & 0xFF) + "." +
                                ((ipNum >> 8) & 0xFF) + "." +
                                (ipNum & 0xFF);
                    return new String[]{ip, String.valueOf(port)};
                } catch (Exception ignored) {}
            }
        }

        // 2. Check if Direct IP:Port (e.g. "192.168.1.5:9876" or "localhost:9876")
        if (trimmed.contains(":")) {
            String[] parts = trimmed.split(":");
            if (parts.length == 2) {
                try {
                    int port = Integer.parseInt(parts[1].trim());
                    return new String[]{parts[0].trim(), String.valueOf(port)};
                } catch (Exception ignored) {}
            }
        }

        // 3. Check if plain IP given (use default port)
        if (trimmed.split("\\.").length == 4 || trimmed.equalsIgnoreCase("localhost")) {
            return new String[]{trimmed, String.valueOf(DEFAULT_PORT)};
        }

        return null;
    }
}
