package kaptainwutax.seedcrackerX.bedrock;

import kaptainwutax.seedcrackerX.finder.Finder;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;

/**
 * Bedrock structure generation parameters, following {@code repos/mcbe-seedcracker/core/data/structures.json}.
 * Regular structures are placed from an MT19937 RNG seeded with
 * {@code worldSeed + (rx * 2570712328 + rz * 4048968661 + salt)}; special structures
 * use the per-chunk decoration or carver RNG; Java LCG structures (Trail Ruins,
 * Trial Chamber, Abandoned Camp) use the Java 48-bit LCG region seed and depend
 * only on the lower 48 bits of the 64-bit Bedrock world seed.
 *
 * <p>The coordinates fed to the cracker must be the <b>locating chunk</b> of the
 * structure (see {@code repos/mcbe-seedcracker/cli/README.md}, "Structure Chunk
 * Location Method"):</p>
 * <ul>
 *   <li>Desert Temple / Ocean Monument: chunk containing the center position.</li>
 *   <li>Swamp Hut / Jungle Temple / Igloo / Ruined Portal / Desert Well / Amethyst Geode:
 *       chunk where the structure covers the largest chunk area.</li>
 *   <li>End City: chunk of the entrance shulker square.</li>
 *   <li>Shipwreck: bow chunk (complete) or largest-area chunk.</li>
 *   <li>Village: chunk containing the bell closest to the structure center (4-chunk grid).</li>
 *   <li>Pillager Outpost: tower chunk (4-chunk grid).</li>
 *   <li>Woodland Mansion: chunk containing the second-floor stairs fence.</li>
 *   <li>Ancient City: one of the two chunks containing the reinforced deepslate portal (4-chunk grid).</li>
 *   <li>Ocean Ruins / Nether Complexes / Buried Treasure / Trial Chamber / Trail Ruins / Abandoned Camp:
 *       chunk where the structure covers the largest chunk area.</li>
 * </ul>
 * <p>{@link #grid} is 4 exactly for the structures that are solved on a 4-chunk grid
 * ({@code FOUR_GRID_STRUCTURES} in {@code repos/mcbe-seedcracker/core/low32.py}); every
 * other structure uses its exact origin chunk.</p>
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
    FORTRESS_114("Nether Fortress", 0, 16, 8, false, 1, 1.11f, 1.15f, 4),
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
    // Special structures (decoration/carver RNG); spType is the sp_type from crack_low32.c
    DESERT_WELL("Desert Well", -1160484816, 0, 0, false, 1, 1.13f, Float.MAX_VALUE, 0),
    AMETHYST_GEODE("Amethyst Geode", 1974035328, 0, 0, false, 1, 1.18f, Float.MAX_VALUE, 1),
    GEODE_117("Amethyst Geode", 1974035328, 0, 0, false, 1, 1.17f, 1.17f, 3),
    MINESHAFT("Abandoned Mineshaft", 0, 0, 0, false, 1, 1.11f, Float.MAX_VALUE, 2);

    /** Exactly {@code FOUR_GRID_STRUCTURES} from {@code repos/mcbe-seedcracker/core/low32.py}
     * (MT19937 structures solved by trying the 4 origin chunks around the input chunk).
     * Java-LCG structures also have {@code grid == 4} and use the same 4 offsets in
     * {@link #originOffsets()}, but belong to the high-32 LCG stage, not low32.py's set. */
    public static final Set<String> FOUR_GRID_STRUCTURES = Collections.unmodifiableSet(
            Set.of("village", "village_116", "igloo", "pillager_outpost",
                    "ruined_portal_overworld", "ruined_portal_nether", "ancient_city"));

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

    /** Center block coordinate of a locating chunk; always lies inside that chunk. */
    public static int centerBlock(int chunkCoord) {
        return chunkCoord * 16 + 8;
    }

    /** Locating chunk coordinate containing the given block coordinate. */
    public static int chunkOf(int blockCoord) {
        return blockCoord >> 4;
    }

    /** Candidate origin chunks relative to a locating chunk (4-chunk grid or exact origin). */
    public int[][] originOffsets() {
        if (grid == 4) return new int[][]{{0, 0}, {0, 1}, {1, 0}, {1, 1}};
        return new int[][]{{0, 0}};
    }

    /** Locating-chunk rule from {@code repos/mcbe-seedcracker/cli/README.md}. */
    public String locatingHint() {
        return switch (this) {
            case DESERT_TEMPLE, OCEAN_MONUMENT -> "Chunk containing the structure center (exact origin chunk).";
            case SWAMP_HUT, JUNGLE_TEMPLE, IGLOO, RUINED_PORTAL_OVERWORLD, RUINED_PORTAL_NETHER,
                 DESERT_WELL, AMETHYST_GEODE, GEODE_117, OCEAN_RUINS, OCEAN_RUINS_116,
                 NETHER_COMPLEXES, BURIED_TREASURE, MINESHAFT ->
                    "Chunk where the structure covers the largest chunk area.";
            case SHIPWRECK, SHIPWRECK_116 ->
                    "Chunk containing the bow (complete shipwreck), or largest chunk area (incomplete).";
            case END_CITY -> "Chunk of the entrance shulker square (exact origin chunk).";
            case VILLAGE, VILLAGE_116 -> "Chunk containing the bell closest to the center of the village (4-chunk origin grid).";
            case PILLAGER_OUTPOST -> "Chunk containing the outpost tower (4-chunk origin grid).";
            case MANSION -> "Chunk where the fence of the second-floor stairs covers the largest area (exact origin chunk).";
            case ANCIENT_CITY -> "One of the two chunks containing the reinforced deepslate portal (4-chunk origin grid).";
            case FORTRESS_114 -> "Coordinates of the fortress start block (/tp anchor*16+11).";
            case TRAIL_RUINS, TRIAL_CHAMBER, ABANDONED_CAMP -> "Chunk where the structure covers the largest area (4-chunk origin grid, Java LCG).";
        };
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
            case MANSION -> MANSION;
            case VILLAGE -> legacy ? VILLAGE_116 : VILLAGE;
            case ANCIENT_CITY -> ANCIENT_CITY;
            case OCEAN_RUINS -> legacy ? OCEAN_RUINS_116 : OCEAN_RUINS;
            case RUINED_PORTAL -> null; // dimension-specific: RUINED_PORTAL_OVERWORLD / RUINED_PORTAL_NETHER
            case TRIAL_CHAMBERS -> TRIAL_CHAMBER;
            case TRAIL_RUINS -> TRAIL_RUINS;
            case ABANDONED_CAMP -> ABANDONED_CAMP;
            case NETHER_COMPLEXES -> version != null && version.apiVersion < 1.16f ? FORTRESS_114 : NETHER_COMPLEXES;
            case AMETHYST_GEODE -> version != null && version.apiVersion == 1.17f ? GEODE_117 : AMETHYST_GEODE;
            case MINESHAFT -> MINESHAFT;
            // Java decorators and Bedrock special structures need exact block offsets / are not region-seeded.
            case DUNGEON, EMERALD_ORE, END_PILLARS, END_GATEWAY, WARPED_FUNGUS, BIOME -> null;
        };
        return (s != null && s.isAvailable(version)) ? s : null;
    }

    /** Resolves the version-specific variant for a structure name, including legacy aliases. */
    public static BedrockStructure forVersion(BedrockStructure base, BedrockVersion version) {
        if (base == null || version == null) return base;
        BedrockStructure resolved = switch (base) {
            case VILLAGE -> version.apiVersion < 1.18f ? VILLAGE_116 : VILLAGE;
            case OCEAN_RUINS -> version.apiVersion < 1.18f ? OCEAN_RUINS_116 : OCEAN_RUINS;
            case SHIPWRECK -> version.apiVersion < 1.18f ? SHIPWRECK_116 : SHIPWRECK;
            case AMETHYST_GEODE -> version.apiVersion == 1.17f ? GEODE_117 : AMETHYST_GEODE;
            case NETHER_COMPLEXES -> version.apiVersion < 1.16f ? FORTRESS_114 : NETHER_COMPLEXES;
            default -> base;
        };
        return resolved.isAvailable(version) ? resolved : null;
    }

    public static BedrockStructure byName(String name) {
        if (name == null) return null;
        String n = name.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (BedrockStructure s : values()) {
            if (s.name().toLowerCase(Locale.ROOT).equals(n) || s.displayName.toLowerCase(Locale.ROOT).equals(n)) return s;
        }
        return switch (n) {
            case "woodland_mansion" -> MANSION;
            case "pillager_outpost" -> PILLAGER_OUTPOST;
            case "desert_temple" -> DESERT_TEMPLE;
            case "jungle_temple" -> JUNGLE_TEMPLE;
            case "monument" -> OCEAN_MONUMENT;
            case "ruined_portal" -> RUINED_PORTAL_OVERWORLD;
            case "ruined_portal_nether" -> RUINED_PORTAL_NETHER;
            case "nether_fortress", "nether_complex", "bastion", "bastion_remnant" -> NETHER_COMPLEXES;
            case "trial_chambers" -> TRIAL_CHAMBER;
            case "mineshaft", "abandoned_mineshaft" -> MINESHAFT;
            case "amethyst_geode", "geode" -> AMETHYST_GEODE;
            default -> null;
        };
    }
}
