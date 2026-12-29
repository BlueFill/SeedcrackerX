package kaptainwutax.seedcrackerX.bedrock;

import kaptainwutax.seedcrackerX.finder.Finder;

import java.util.Locale;

/**
 * Bedrock structure generation parameters, following {@code repos/mcbe-seedcracker/core/data/structures.json}.
 * Regular structures are placed from an MT19937 RNG seeded with
 * {@code worldSeed + (rx * 2570712328 + rz * 4048968661 + salt)}; special structures
 * use the per-chunk decoration or carver RNG; Java LCG structures (Trail Ruins,
 * Trial Chamber, Abandoned Camp) use the Java 48-bit LCG region seed and depend
 * only on the lower 48 bits of the 64-bit Bedrock world seed.
 */
public enum BedrockStructure {
    VILLAGE("Village", 10387312, 34, 8, true, 4, 1.18f, Float.MAX_VALUE, -1),
    VILLAGE_116("Village", 10387312, 27, 10, true, 4, 1.11f, 1.17f, -1),
    MANSION("Woodland Mansion", 10387319, 80, 20, true, 1, 1.11f, Float.MAX_VALUE, -1),
    OCEAN_MONUMENT("Ocean Monument", 10387313, 32, 5, true, 1, 1.11f, Float.MAX_VALUE, -1),
    ANCIENT_CITY("Ancient City", 20083232, 24, 8, true, 4, 1.18f, Float.MAX_VALUE, -1),
    OCEAN_RUINS("Ocean Ruins", 14357621, 20, 8, false, 1, 1.18f, Float.MAX_VALUE, -1),
    OCEAN_RUINS_116("Ocean Ruins", 14357621, 12, 7, true, 1, 1.11f, 1.17f, -1),
    SHIPWRECK("Shipwreck", 165745295, 24, 4, false, 1, 1.18f, Float.MAX_VALUE, -1),
    SHIPWRECK_116("Shipwreck", 165745295, 10, 5, true, 1, 1.11f, 1.17f, -1),
    NETHER_COMPLEXES("Nether Fortress/Bastion", 30084232, 30, 4, false, 1, 1.16f, Float.MAX_VALUE, -1),
    DESERT_TEMPLE("Desert Temple", 14357617, 32, 8, false, 1, 1.11f, Float.MAX_VALUE, -1),
    IGLOO("Igloo", 14357617, 32, 8, false, 4, 1.11f, Float.MAX_VALUE, -1),
    SWAMP_HUT("Swamp Hut", 14357617, 32, 8, false, 1, 1.11f, Float.MAX_VALUE, -1),
    JUNGLE_TEMPLE("Jungle Temple", 14357617, 32, 8, false, 1, 1.11f, Float.MAX_VALUE, -1),
    PILLAGER_OUTPOST("Pillager Outpost", 165745296, 80, 24, true, 4, 1.11f, Float.MAX_VALUE, -1),
    RUINED_PORTAL_OVERWORLD("Ruined Portal (Overworld)", 40552231, 40, 15, false, 4, 1.16f, Float.MAX_VALUE, -1),
    RUINED_PORTAL_NETHER("Ruined Portal (Nether)", 40552231, 25, 10, false, 4, 1.16f, Float.MAX_VALUE, -1),
    BURIED_TREASURE("Buried Treasure", 16842397, 4, 2, true, 1, 1.11f, Float.MAX_VALUE, -1),
    END_CITY("End City", 10387313, 20, 11, true, 1, 1.11f, Float.MAX_VALUE, -1),
    // Java LCG structures: same positions on Java and Bedrock (mcbe-seedcracker high32.py).
    TRAIL_RUINS("Trail Ruins", 83469867, 34, 8, false, 4, 1.21f, Float.MAX_VALUE, -1, RngType.JAVA_LCG),
    TRIAL_CHAMBER("Trial Chamber", 94251327, 34, 12, false, 4, 1.21f, Float.MAX_VALUE, -1, RngType.JAVA_LCG),
    ABANDONED_CAMP("Abandoned Camp", 91231127, 37, 8, false, 4, 26.0f, Float.MAX_VALUE, -1, RngType.JAVA_LCG),
    // Special structures (decoration RNG); spType is the sp_type from crack_low32.c
    DESERT_WELL("Desert Well", -1160484816, 0, 0, false, 1, 1.13f, Float.MAX_VALUE, 0);

    public enum RngType {
        MT19937,
        JAVA_LCG
    }

    public final String displayName;
    public final int salt;
    public final int spacing;
    public final int separation;
    public final boolean triangular;
    public final int grid; // 1 or 4
    public final float minVersion;
    public final float maxVersion;
    /** -1 for regular structures, otherwise the sp_type from mcbe-seedcracker. */
    public final int spType;
    public final RngType rngType;

    BedrockStructure(String displayName, int salt, int spacing, int separation, boolean triangular,
                     int grid, float minVersion, float maxVersion, int spType) {
        this(displayName, salt, spacing, separation, triangular, grid, minVersion, maxVersion, spType, RngType.MT19937);
    }

    BedrockStructure(String displayName, int salt, int spacing, int separation, boolean triangular,
                     int grid, float minVersion, float maxVersion, int spType, RngType rngType) {
        this.displayName = displayName;
        this.salt = salt;
        this.spacing = spacing;
        this.separation = separation;
        this.triangular = triangular;
        this.grid = grid;
        this.minVersion = minVersion;
        this.maxVersion = maxVersion;
        this.spType = spType;
        this.rngType = rngType;
    }

    public boolean isSpecial() {
        return spType >= 0;
    }

    public boolean isJavaLcg() {
        return rngType == RngType.JAVA_LCG;
    }

    public int offsetRange() {
        return spacing - separation;
    }

    public boolean isAvailable(BedrockVersion version) {
        if (version == null) return false;
        float v = version.apiVersion + 1e-6f;
        return v >= minVersion && v <= maxVersion + 1e-6f;
    }

    /** Returns the version-specific variant for a Java finder type, or null when unsupported. */
    public static BedrockStructure forFinderType(Finder.Type type, BedrockVersion version) {
        boolean legacy = version != null && version.apiVersion < 1.18f;
        BedrockStructure s = switch (type) {
            case BURIED_TREASURE -> BURIED_TREASURE;
            case DESERT_TEMPLE -> DESERT_TEMPLE;
            case END_CITY -> END_CITY;
            case JUNGLE_TEMPLE -> JUNGLE_TEMPLE;
            case MONUMENT -> OCEAN_MONUMENT;
            case SWAMP_HUT -> SWAMP_HUT;
            case SHIPWRECK -> legacy ? SHIPWRECK_116 : SHIPWRECK;
            case PILLAGER_OUTPOST -> PILLAGER_OUTPOST;
            case IGLOO -> IGLOO;
            case DESERT_WELL -> DESERT_WELL;
            case TRIAL_CHAMBERS -> TRIAL_CHAMBER;
            default -> null;
        };
        return (s != null && s.isAvailable(version)) ? s : null;
    }

    public static BedrockStructure byName(String name) {
        if (name == null) return null;
        String n = name.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (BedrockStructure s : values()) {
            if (s.name().toLowerCase(Locale.ROOT).equals(n) || s.displayName.toLowerCase(Locale.ROOT).equals(n)) return s;
        }
        return null;
    }
}
