package kaptainwutax.seedcrackerX.bedrock;

import java.util.Arrays;
import java.util.List;

public enum BedrockVersion {
    V1_11(1.11f, "1.11"),
    V1_14(1.14f, "1.14"),
    V1_16(1.16f, "1.16"),
    V1_17(1.17f, "1.17"),
    V1_18(1.18f, "1.18"),
    V1_19(1.19f, "1.19"),
    V1_20(1.20f, "1.20"),
    V1_21(1.21f, "1.21"),
    V26_0(26.0f, "26.0+");

    public final float apiVersion;
    public final String label;

    BedrockVersion(float apiVersion, String label) {
        this.apiVersion = apiVersion;
        this.label = label;
    }

    public static BedrockVersion latest() {
        return V26_0;
    }

    public static List<BedrockVersion> supported() {
        return Arrays.asList(values());
    }

    public static BedrockVersion fromString(String s) {
        if (s == null) return latest();
        String n = s.trim().toLowerCase().replace("v", "").replace("_", ".");
        for (BedrockVersion v : values()) {
            if (v.label.equals(n) || String.valueOf(v.apiVersion).equals(n) || v.name().equalsIgnoreCase(s)) return v;
        }
        // try parse float
        try {
            float f = Float.parseFloat(n);
            BedrockVersion best = V1_11;
            for (BedrockVersion v : values()) {
                if (f >= v.apiVersion) best = v;
            }
            return best;
        } catch (NumberFormatException ignored) {
            return latest();
        }
    }

    public static BedrockVersion fromProtocolName(String protocolName) {
        if (protocolName == null) return null;
        // e.g. "Bedrock 1.21.50", "Bedrock 26.10.04"
        String lower = protocolName.toLowerCase();
        int idx = lower.indexOf("bedrock");
        if (idx < 0) return null;
        String ver = lower.substring(idx + "bedrock".length()).trim();
        // ver like "1.21.50" or "26.10.04"
        String[] parts = ver.split("\\.");
        if (parts.length < 2) return fromString(ver);
        try {
            int major = Integer.parseInt(parts[0]);
            int minor = Integer.parseInt(parts[1]);
            // Some Bedrock builds report the 2026+ line as "1.26.x"; treat it as 26.x.
            if (major == 1 && minor >= 26) return V26_0;
            float majorMinor = Float.parseFloat(parts[0] + "." + parts[1]);
            return fromString(String.valueOf(majorMinor));
        } catch (NumberFormatException e) {
            return fromString(ver);
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
