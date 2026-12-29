package kaptainwutax.seedcrackerX.bedrock;

import kaptainwutax.seedcrackerX.finder.Finder;

/**
 * One Bedrock structure sample: the <b>locating chunk</b> plus the block coordinate
 * used for display and (for special structures) the exact in-chunk offsets.
 * The locating chunk is the chunk that seeds structure generation: for 4-chunk-grid
 * structures {@link BedrockStructure#originOffsets()} tests the input chunk and its
 * three (x+1, z+1) neighbours; all other structures use the exact input chunk.
 */
public class BedrockStructureData {
    private static final long CONST_A = 2570712328L;
    private static final long CONST_B = 4048968661L;

    public final BedrockStructure structure;
    public final int chunkX;
    public final int chunkZ;
    public final int blockX;
    public final int blockZ;
    /** Chunk-local offsets used by special structures (desert well, legacy fortress). */
    public final int dx;
    public final int dz;

    public BedrockStructureData(BedrockStructure structure, int chunkX, int chunkZ, int blockX, int blockZ) {
        this(structure, chunkX, chunkZ, blockX, blockZ, (blockX & 15), (blockZ & 15));
    }

    public BedrockStructureData(BedrockStructure structure, int chunkX, int chunkZ, int blockX, int blockZ, int dx, int dz) {
        this.structure = structure;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.blockX = blockX;
        this.blockZ = blockZ;
        this.dx = dx;
        this.dz = dz;
    }

    /** Creates a sample located at the center of the given locating chunk. */
    public static BedrockStructureData at(BedrockStructure structure, int chunkX, int chunkZ) {
        return new BedrockStructureData(structure, chunkX, chunkZ,
                BedrockStructure.centerBlock(chunkX), BedrockStructure.centerBlock(chunkZ), 0, 0);
    }

    public static BedrockStructureData from(Finder.Type type, BedrockVersion version,
                                            int chunkX, int chunkZ, int blockX, int blockZ) {
        BedrockStructure s = BedrockStructure.forFinderType(type, version);
        return s == null ? null : new BedrockStructureData(s, chunkX, chunkZ, blockX, blockZ);
    }

    /**
     * Bedrock desert well anchor at {@code (chunkX*16+dx, chunkZ*16+dz)}.
     * Bedrock's decoration RNG draws {@code dz} first and {@code dx} second;
     * {@link BedrockMT#checkSpecial(int, int, int, int, int, int)} already
     * accounts for that order, so {@code dx/dz} here are physical block offsets.
     */
    public static BedrockStructureData desertWell(int chunkX, int chunkZ, int offsetX, int offsetZ) {
        int blockX = (chunkX << 4) + offsetX;
        int blockZ = (chunkZ << 4) + offsetZ;
        return new BedrockStructureData(BedrockStructure.DESERT_WELL, chunkX, chunkZ, blockX, blockZ, offsetX, offsetZ);
    }

    /** Amethyst geode (1.18+): the center is fixed at (cx*16+4, cz*16+4); RNG needs origin chunk only. */
    public static BedrockStructureData amethystGeode(int chunkX, int chunkZ, BedrockVersion version) {
        BedrockStructure s = BedrockStructure.forVersion(BedrockStructure.AMETHYST_GEODE, version);
        if (s == null) return null;
        return new BedrockStructureData(s, chunkX, chunkZ, (chunkX << 4) + 4, (chunkZ << 4) + 4, 0, 0);
    }

    /** Abandoned mineshaft (carver RNG): anchor is the start-room chunk, viewer icon at cx*16+8. */
    public static BedrockStructureData mineshaft(int chunkX, int chunkZ) {
        return at(BedrockStructure.MINESHAFT, chunkX, chunkZ);
    }

    /**
     * Legacy Nether Fortress (1.11-1.15, sp_type 4): /tp coordinates are the start
     * block (anchorChunk*16+11). Mirrors {@code repos/mcbe-seedcracker/core/low32.py}.
     */
    public static BedrockStructureData fortress114(int blockX, int blockZ, BedrockVersion version) {
        BedrockStructure s = BedrockStructure.forVersion(BedrockStructure.NETHER_COMPLEXES, version);
        if (s == null || s.spType != 4) return null;
        int acx = (blockX - 11) >> 4;
        int acz = (blockZ - 11) >> 4;
        int regX = acx >> 4;
        int regZ = acz >> 4;
        int seedBase = (regX ^ (regZ << 4));
        int dx = (acx & 15) - 4;
        int dz = (acz & 15) - 4;
        if (dx < 0 || dx >= 8 || dz < 0 || dz >= 8) return null;
        return new BedrockStructureData(s, seedBase, 0, blockX, blockZ, dx, dz);
    }

    /** True when the displayed block coordinate lies inside the locating chunk. */
    public boolean isLocatingChunkConsistent() {
        return BedrockStructure.chunkOf(blockX) == chunkX && BedrockStructure.chunkOf(blockZ) == chunkZ;
    }

    /** Used for MT19937-based structures: seed is the lower 32 bits of the world seed. */
    public boolean matchesSeed(int seed) {
        if (structure == null) return false;
        if (structure.isJavaLcg()) return false;
        if (structure.isSpecial()) {
            return BedrockMT.checkSpecial(structure.spType, seed, chunkX, chunkZ, dx, dz);
        }
        for (int[] origin : structure.originOffsets()) {
            int originCx = chunkX + origin[0];
            int originCz = chunkZ + origin[1];
            int rx = Math.floorDiv(originCx, structure.spacing);
            int rz = Math.floorDiv(originCz, structure.spacing);
            int rBase = (int) ((long) rx * CONST_A + (long) rz * CONST_B + (long) structure.salt);
            int rSeed = seed + rBase;
            int ox = Math.floorMod(originCx, structure.spacing);
            int oz = Math.floorMod(originCz, structure.spacing);
            if (BedrockMT.check(rSeed, ox, oz, structure.offsetRange(), structure.triangular)) {
                return true;
            }
        }
        return false;
    }

    /** Used for Java-LCG structures (Trial Chambers, Trail Ruins, Abandoned Camp). */
    public boolean matchesCandidate48(long candidate48) {
        if (structure == null || !structure.isJavaLcg()) return false;
        for (int[] origin : structure.originOffsets()) {
            int originCx = chunkX + origin[0];
            int originCz = chunkZ + origin[1];
            int rx = Math.floorDiv(originCx, structure.spacing);
            int rz = Math.floorDiv(originCz, structure.spacing);
            int ox = Math.floorMod(originCx, structure.spacing);
            int oz = Math.floorMod(originCz, structure.spacing);
            if (BedrockMT.checkJavaLcg(candidate48, ox, oz, rx, rz, structure.salt, structure.offsetRange())) {
                return true;
            }
        }
        return false;
    }

    /** Matches either a 32-bit (MT19937) or 64-bit (Java LCG) Bedrock seed candidate. */
    public boolean matchesSeed(long seed) {
        if (structure == null) return false;
        if (structure.isJavaLcg()) return matchesCandidate48(seed & 0xFFFFFFFFFFFFL);
        return matchesSeed((int) seed);
    }

    @Override
    public String toString() {
        return structure.displayName + " @ chunk(" + chunkX + "," + chunkZ + ") block(" + blockX + "," + blockZ + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BedrockStructureData that)) return false;
        return chunkX == that.chunkX && chunkZ == that.chunkZ && structure == that.structure;
    }

    @Override
    public int hashCode() {
        int result = structure.hashCode();
        result = 31 * result + chunkX;
        result = 31 * result + chunkZ;
        return result;
    }
}
