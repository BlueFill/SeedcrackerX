package kaptainwutax.seedcrackerX.bedrock;

import java.lang.reflect.Method;

/**
 * Detects the server/target protocol version through ViaFabricPlus(-bedrock) without
 * adding a hard dependency on it. ViaFabricPlus >= 5 uses the
 * {@code com.viaversion.viafabricplus} package, older builds use
 * {@code de.florianmichael.viafabricplus}.
 */
public final class BedrockConnection {
    private BedrockConnection() {
    }

    private static final String[] TRANSLATORS = {
            "com.viaversion.viafabricplus.protocoltranslator.ProtocolTranslator",
            "de.florianmichael.viafabricplus.protocoltranslator.ProtocolTranslator",
            "com.viaversion.viafabricplus.api.ViaFabricPlusAPI",
            "com.viaversion.viafabricplus.ViaFabricPlus",
            "de.florianmichael.viafabricplus.ViaFabricPlus"
    };

    public static String detectServerVersionName() {
        // Static ProtocolTranslator.getTargetVersion() -> ProtocolVersion.getName()
        for (String name : TRANSLATORS) {
            String version = tryStaticTargetVersion(name);
            if (version != null) return version;
        }

        // ViaFabricPlus.api().protocolTranslation().getTargetVersion()
        for (String name : new String[]{
                "com.viaversion.viafabricplus.ViaFabricPlus",
                "de.florianmichael.viafabricplus.ViaFabricPlus"
        }) {
            String version = tryApiTargetVersion(name);
            if (version != null) return version;
        }

        // Last resort: ViaVersion's player version; map it through ProtocolVersion if available.
        try {
            Class<?> via = Class.forName("com.viaversion.viaversion.api.Via");
            Object api = via.getMethod("getAPI").invoke(null);
            if (api == null) return null;
            Object playerVersion = api.getClass().getMethod("getPlayerVersion", java.util.UUID.class)
                    .invoke(api, net.minecraft.client.Minecraft.getInstance().getUser().getProfileId());
            if (playerVersion instanceof Number number) {
                int protocolId = number.intValue();
                try {
                    Object protocol = api.getClass().getMethod("getProtocolVersion", int.class).invoke(api, protocolId);
                    if (protocol != null) return String.valueOf(protocol);
                } catch (ReflectiveOperationException ignored) {
                }
                return String.valueOf(protocolId);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String tryStaticTargetVersion(String className) {
        try {
            Class<?> cls = Class.forName(className);
            Method method = cls.getMethod("getTargetVersion");
            return extractName(method.invoke(null));
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String tryApiTargetVersion(String className) {
        try {
            Class<?> cls = Class.forName(className);
            Object api = null;
            try {
                api = cls.getMethod("api").invoke(null);
            } catch (ReflectiveOperationException ignored) {
                api = cls.getMethod("getImpl").invoke(null);
            }
            if (api == null) return null;
            try {
                Method translation = api.getClass().getMethod("protocolTranslation");
                Object subApi = translation.invoke(api);
                return extractName(subApi.getClass().getMethod("getTargetVersion").invoke(subApi));
            } catch (ReflectiveOperationException ignored) {
                return extractName(api.getClass().getMethod("getTargetVersion").invoke(api));
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String extractName(Object version) {
        if (version == null) return null;
        try {
            Object name = version.getClass().getMethod("getName").invoke(version);
            if (name != null && !String.valueOf(name).isEmpty()) return String.valueOf(name);
        } catch (ReflectiveOperationException ignored) {
        }
        return String.valueOf(version);
    }

    public static boolean isBedrockConnection() {
        String name = detectServerVersionName();
        if (name == null) return false;
        String lower = name.toLowerCase();
        return lower.contains("bedrock") || lower.contains("pocket") || lower.contains("pe ");
    }
}
