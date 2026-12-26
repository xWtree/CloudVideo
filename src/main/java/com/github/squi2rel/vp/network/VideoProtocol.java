package com.github.squi2rel.vp.network;

import java.nio.charset.StandardCharsets;

public final class VideoProtocol {
    public static final String WIRE_REVISION = "vp5";
    public static final int MAX_TOKEN_BYTES = 16;
    private static final int LEGACY_WIRE_REVISION = 2;
    private static final int REPORTING_WIRE_REVISION = 4;
    private static final int IDLE_PLAY_MUTATION_WIRE_REVISION = 5;

    private VideoProtocol() {
    }

    public static String token(String version) {
        String release = safe(version);
        // 2.0.21 首次支持观影区显示名。后续纯界面更新继续向旧服务端声明该能力。
        String token = (supportsAreaDisplayNames(release) ? "2.0.21" : wireRelease(release)) + "|" + WIRE_REVISION;
        int length = token.getBytes(StandardCharsets.UTF_8).length;
        if (length > MAX_TOKEN_BYTES) {
            throw new IllegalArgumentException("CloudVideo protocol token exceeds " + MAX_TOKEN_BYTES + " UTF-8 bytes");
        }
        return token;
    }

    public static String handshakeToken(String version) {
        return "2.0.3".equals(releaseVersion(version)) ? token("2.0.2") : token(version);
    }

    public static String queueClientToken(String version) {
        // vp05 与 vp5 的数值版本相同，旧服务端仍可完成握手。
        return handshakeToken(version).replace("|vp5", "|vp05");
    }

    public static boolean requestsQueueRevisions(String token) {
        return normalize(token).endsWith("|vp05");
    }

    public static String legacyToken() {
        return "2.0.1|vp" + LEGACY_WIRE_REVISION;
    }

    public static boolean compatible(String localVersion, String remoteToken) {
        String localRelease = wireRelease(releaseVersion(localVersion));
        String remoteRelease = wireRelease(releaseVersion(remoteToken));
        if (localRelease.isEmpty() || remoteRelease.isEmpty() || !supportedWireRevision(remoteToken)) return false;
        return localRelease.equals(remoteRelease)
                || optionalUpdateRelease(localRelease) && optionalUpdateRelease(remoteRelease);
    }

    public static String responseToken(String localVersion, String remoteToken) {
        String normalized = normalize(remoteToken);
        return compatible(localVersion, normalized) && !normalized.isEmpty() ? normalized : token(localVersion);
    }

    public static boolean allowedForRejectedClient(VideoPacketType type) {
        return type == VideoPacketType.PROTOCOL_REJECT
                || type == VideoPacketType.RESET_CLIENT
                || type == VideoPacketType.CONFIG;
    }

    public static String displayVersion(String token) {
        return releaseVersion(token);
    }

    public static boolean supportsClientPlaybackReporting(String token) {
        return wireRevision(token) >= REPORTING_WIRE_REVISION;
    }

    public static boolean supportsIdlePlayMutations(String token) {
        return wireRevision(token) >= IDLE_PLAY_MUTATION_WIRE_REVISION;
    }

    public static boolean supportsAreaDisplayNames(String token) {
        String release = releaseVersion(token);
        return switch (release) {
            case "2.0.21", "2.0.22", "2.0.23", "2.0.24", "2.0.25", "2.0.26", "2.0.27", "2.0.28", "2.0.29", "2.0.30", "2.0.31", "2.0.32", "2.0.33", "2.0.34", "2.0.35", "2.0.36", "2.0.37", "2.0.38", "2.0.39", "2.0.40", "2.0.41", "2.0.42", "2.0.43", "2.0.44", "2.0.45", "2.0.46", "2.0.47", "2.0.48", "2.0.49", "2.0.50", "2.0.51", "2.0.52", "2.0.53", "2.0.54", "2.0.55", "2.0.56", "2.0.57", "2.0.58", "2.0.59", "2.0.60", "2.0.61", "2.0.62", "2.0.63", "2.0.64", "2.0.65", "2.0.66", "2.0.67", "2.0.68" -> true;
            default -> false;
        };
    }

    public static int wireRevision(String token) {
        String normalized = normalize(token);
        int separator = normalized.indexOf('|');
        if (separator < 0 || separator + 3 > normalized.length()) return -1;
        String revision = normalized.substring(separator + 1).trim();
        if (!revision.startsWith("vp") || revision.length() == 2) return -1;
        try {
            return Integer.parseInt(revision.substring(2));
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static boolean supportedWireRevision(String token) {
        int revision = wireRevision(token);
        return revision == LEGACY_WIRE_REVISION
                || revision == REPORTING_WIRE_REVISION
                || revision == IDLE_PLAY_MUTATION_WIRE_REVISION;
    }

    private static boolean optionalUpdateRelease(String release) {
        return "2.0.1".equals(release) || "2.0.2".equals(release)
                || "2.0.3".equals(release) || "2.0.4".equals(release);
    }

    private static String wireRelease(String release) {
        // CloudVideo 界面改版沿用 2.0.11 握手和数据包。
        return switch (release) {
            case "2.0.12", "2.0.13", "2.0.14", "2.0.15", "2.0.16", "2.0.17", "2.0.18", "2.0.19", "2.0.20", "2.0.21", "2.0.22", "2.0.23", "2.0.24", "2.0.25", "2.0.26", "2.0.27", "2.0.28", "2.0.29", "2.0.30", "2.0.31", "2.0.32", "2.0.33", "2.0.34", "2.0.35", "2.0.36", "2.0.37", "2.0.38", "2.0.39", "2.0.40", "2.0.41", "2.0.42", "2.0.43", "2.0.44", "2.0.45", "2.0.46", "2.0.47", "2.0.48", "2.0.49", "2.0.50", "2.0.51", "2.0.52", "2.0.53", "2.0.54", "2.0.55", "2.0.56", "2.0.57", "2.0.58", "2.0.59", "2.0.60", "2.0.61", "2.0.62", "2.0.63", "2.0.64", "2.0.65", "2.0.66", "2.0.67", "2.0.68" -> "2.0.11";
            // B站服务端修复没有数据包变更，继续声明 2.0.8 协议。
            case "2.0.9", "2.0.10" -> "2.0.8";
            default -> release;
        };
    }

    private static String releaseVersion(String token) {
        String normalized = normalize(token);
        int separator = normalized.indexOf('|');
        return (separator < 0 ? normalized : normalized.substring(0, separator)).trim();
    }

    private static String normalize(String value) {
        return safe(value).trim();
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
