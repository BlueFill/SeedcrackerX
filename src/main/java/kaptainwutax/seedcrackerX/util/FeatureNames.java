package kaptainwutax.seedcrackerX.util;

import com.seedfinding.mcfeature.Feature;

/**
 * Safe display/serialization name for a feature. Some mc_feature classes (and custom
 * structures such as TrialChambers) are not registered in Structure.CLASS_TO_NAME,
 * so {@link Feature#getName()} can return null. Never emit "null" to the user or
 * to a saved data file.
 */
public final class FeatureNames {
    private FeatureNames() {
    }

    public static String get(Feature<?, ?> feature) {
        if (feature == null) return "unknown";
        return get(feature.getClass(), feature.getName());
    }

    public static String get(Class<?> featureClass, String declaredName) {
        if (declaredName != null && !declaredName.isBlank()) return declaredName;
        if (featureClass == null) return "unknown";
        return snakeCase(featureClass.getSimpleName());
    }

    private static String snakeCase(String simpleName) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < simpleName.length(); i++) {
            char c = simpleName.charAt(i);
            if (Character.isUpperCase(c)) {
                boolean boundary = i > 0 && (Character.isLowerCase(simpleName.charAt(i - 1))
                        || (i + 1 < simpleName.length() && Character.isLowerCase(simpleName.charAt(i + 1))));
                if (boundary && sb.length() > 0) sb.append('_');
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.length() == 0 ? "unknown" : sb.toString();
    }
}
