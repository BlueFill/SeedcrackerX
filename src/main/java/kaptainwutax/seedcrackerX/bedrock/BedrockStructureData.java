package kaptainwutax.seedcrackerX.bedrock;

import kaptainwutax.seedcrackerX.finder.Finder;

public class BedrockStructureData {
    private static final long CONST_A = 2570712328L;
    private static final long CONST_B = 4048968661L;

    public final BedrockStructure structure;
    public final int chunkX;
    public final int chunkZ;
    public final int blockX;
    public final int blockZ;
    /** Chunk-local offsets used by special structures (desert well). */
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

    public static BedrockStructureData from(Finder.Type type, BedrockVersion version,
                                            int chunkX, int chunkZ, int blockX, int blockZ) {
        BedrockStructure s = BedrockStructure.forFinderType(type, version);
        return s == null ? null : new BedrockStructureData(s, chunkX, chunkZ, blockX, blockZ);
    }

    /** Java DesertWell uses offsetX first then offsetZ; Bedrock uses dz first then dx. */
    public static BedrockStructureData desertWell(int chunkX, int chunkZ, int offsetX, int offsetZ) {
        int blockX = (chunkX << 4) + offsetX;
        int blockZ = (chunkZ << 4) + offsetZ;
        return new BedrockStructureData(BedrockStructure.DESERT_WELL, chunkX, chunkZ, blockX, blockZ, offsetZ, offsetX);
    }

    /** Used for MT19937-based structures: seed is the lower 32 bits of the world seed. */
    public boolean matchesSeed(int seed) {
        if (structure == null) return false;
        if (structure.isJavaLcg()) return false;
        if (structure.isSpecial()) {
            return BedrockMT.checkSpecial(structure.spType, seed, chunkX, chunkZ, dx, dz);
        }
        for (int[] origin : origins()) {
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
        for (int[] origin : origins()) {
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

    private int[][] origins() {
        if (structure.grid == 4) return new int[][]{{0, 0}, {0, 1}, {1, 0}, {1, 1}};
        return new int[][]{{0, 0}};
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
