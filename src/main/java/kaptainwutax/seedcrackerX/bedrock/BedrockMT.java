package kaptainwutax.seedcrackerX.bedrock;

/**
 * MT19937 utilities for Bedrock structure placement.
 * Ported from {@code repos/mcbe-seedcracker/core/native_src/crack_low32.c}.
 */
public final class BedrockMT {
    private static final int MT_MAGIC = 0x9908B0DF;
    private static final int MT_UPPER_MASK = 0x80000000;
    private static final int MT_LOWER_MASK = 0x7FFFFFFF;

    private static final long JLCG_K = 0x5DEECE66DL;
    private static final long JLCG_B = 0xBL;
    private static final long JLCG_MASK48 = (1L << 48) - 1;
    private static final long REGION_A = 341873128712L;
    private static final long REGION_B = 132897987541L;

    private static final int SP_WELL = 0;
    private static final int SP_GEODE = 1;
    private static final int SP_MINESHAFT = 2;
    private static final int SP_GEODE_117 = 3;
    private static final int SP_FORTRESS_114 = 4;

    private static final int SP_WELL_SALT = (int) 3134482480L; // -1160484816
    private static final int SP_WELL_RARITY = 500;
    private static final int SP_GEODE_SALT = 1974035328;
    private static final int SP_GEODE_RARITY = 24;
    private static final int SP_GEODE_RARITY_117 = 53;

    private BedrockMT() {
    }

    public static int temper(int y) {
        y ^= (y >>> 11);
        y ^= (y << 7) & 0x9d2c5680;
        y ^= (y << 15) & 0xefc60000;
        y ^= (y >>> 18);
        return y;
    }

    private static int nextInit(int mPrev, int i) {
        return 0x6c078965 * (mPrev ^ (mPrev >>> 30)) + i;
    }

    private static int twistValue(int xorWord, int upper, int lower) {
        int y = (upper & MT_UPPER_MASK) | (lower & MT_LOWER_MASK);
        int val = xorWord ^ (y >>> 1);
        if ((y & 1) != 0) val ^= MT_MAGIC;
        return val;
    }

    /** Checks a linear spread structure (2 MT outputs: ox, oz). */
    public static boolean checkLinear(int rSeed, int targetOx, int targetOz, int offsetRange) {
        if (offsetRange <= 0) return false;
        int mPrev = rSeed;
        int m1 = 0, m2 = 0, m397 = 0, m398 = 0;

        for (int i = 1; i < 399; i++) {
            int mCurr = nextInit(mPrev, i);
            if (i == 1) m1 = mCurr;
            else if (i == 2) m2 = mCurr;
            else if (i == 397) m397 = mCurr;
            else if (i == 398) m398 = mCurr;
            mPrev = mCurr;
        }

        int t0 = temper(twistValue(m397, rSeed, m1));
        if (Integer.remainderUnsigned(t0, offsetRange) != targetOx) return false;

        int t1 = temper(twistValue(m398, m1, m2));
        return Integer.remainderUnsigned(t1, offsetRange) == targetOz;
    }

    /** Checks a triangular spread structure (4 MT outputs). */
    public static boolean checkTriangular(int rSeed, int targetOx, int targetOz, int offsetRange) {
        if (offsetRange <= 0) return false;
        int[] mt = new int[624];
        mt[0] = rSeed;
        for (int i = 1; i < 624; i++) {
            mt[i] = nextInit(mt[i - 1], i);
        }
        for (int i = 0; i < 227; i++) {
            mt[i] = twistValue(mt[i + 397], mt[i], mt[i + 1]);
        }
        for (int i = 227; i < 623; i++) {
            mt[i] = twistValue(mt[i - 227], mt[i], mt[i + 1]);
        }
        mt[623] = twistValue(mt[396], mt[623], mt[0]);

        int t0 = temper(mt[0]);
        int t1 = temper(mt[1]);
        int t2 = temper(mt[2]);
        int t3 = temper(mt[3]);

        int ox = (Integer.remainderUnsigned(t0, offsetRange) + Integer.remainderUnsigned(t1, offsetRange)) / 2;
        int oz = (Integer.remainderUnsigned(t2, offsetRange) + Integer.remainderUnsigned(t3, offsetRange)) / 2;
        return ox == targetOx && oz == targetOz;
    }

    public static boolean check(int rSeed, int targetOx, int targetOz, int offsetRange, boolean triangular) {
        return triangular ? checkTriangular(rSeed, targetOx, targetOz, offsetRange)
                : checkLinear(rSeed, targetOx, targetOz, offsetRange);
    }

    /**
     * Java LCG structure placement used by Bedrock Trial Ruins, Trial Chambers and
     * Abandoned Camp (see {@code repos/mcbe-seedcracker/core/high32.py} and
     * {@code com.seedfinding.mccore.rand.ChunkRand#setRegionSeed}).
     * Only the lower 48 bits of the 64-bit world seed affect the structure position.
     */
    public static boolean checkJavaLcg(long candidate48, int targetOx, int targetOz,
                                       int regionX, int regionZ, int salt, int offsetRange) {
        if (offsetRange <= 0) return false;
        long regionSeed = (candidate48 + ((long) regionX * REGION_A + (long) regionZ * REGION_B + salt)) & JLCG_MASK48;
        JavaLcg rand = new JavaLcg(regionSeed);
        return rand.nextInt(offsetRange) == targetOx && rand.nextInt(offsetRange) == targetOz;
    }

    /** Mirrors com.seedfinding.mcseed.rand.JRand for the Java 48-bit LCG. */
    private static final class JavaLcg {
        private long state;

        JavaLcg(long seed) {
            this.state = (seed ^ JLCG_K) & JLCG_MASK48;
        }

        private long next() {
            state = (state * JLCG_K + JLCG_B) & JLCG_MASK48;
            return state;
        }

        int nextInt(int bound) {
            int bits = (int) (next() >>> 17);
            if ((bound & -bound) == bound) return (int) (((long) bound * bits) >> 31);
            while (true) {
                int value = bits % bound;
                if (bits - value + (bound - 1) >= 0) return value;
                bits = (int) (next() >>> 17);
            }
        }
    }

    /** First two MT(w) outputs >> 1, shared by decoration/carver RNG checks. */
    private static int[] computeDecoAb(int w) {
        int mPrev = w;
        int m1 = 0, m2 = 0, m397 = 0, m398 = 0;
        for (int i = 1; i < 399; i++) {
            int mCurr = nextInit(mPrev, i);
            if (i == 1) m1 = mCurr;
            else if (i == 2) m2 = mCurr;
            else if (i == 397) m397 = mCurr;
            else if (i == 398) m398 = mCurr;
            mPrev = mCurr;
        }
        return new int[]{
                temper(twistValue(m397, w, m1)) >>> 1,
                temper(twistValue(m398, m1, m2)) >>> 1
        };
    }

    private static int decoSeed(int w, int cx, int cz, int salt, int a, int b) {
        int ds = (cx * (a | 1) + cz * (b | 1)) ^ w;
        return (((ds >>> 2) + (ds << 6) + salt - 1640531527) ^ ds);
    }

    /** Desert well: nextInt(500)==0, first nextInt(16) is dz, second is dx. */
    private static boolean checkSpecialWell(int ds, int dx, int dz) {
        int mPrev = ds;
        int m1 = 0, m2 = 0, m3 = 0, m397 = 0, m398 = 0, m399 = 0;
        for (int i = 1; i < 400; i++) {
            int mCurr = nextInit(mPrev, i);
            if (i == 1) m1 = mCurr;
            else if (i == 2) m2 = mCurr;
            else if (i == 3) m3 = mCurr;
            else if (i == 397) m397 = mCurr;
            else if (i == 398) m398 = mCurr;
            else if (i == 399) m399 = mCurr;
            mPrev = mCurr;
        }
        if (Integer.remainderUnsigned(temper(twistValue(m397, ds, m1)), SP_WELL_RARITY) != 0) return false;
        if (Integer.remainderUnsigned(temper(twistValue(m398, m1, m2)), 16) != dz) return false;
        return Integer.remainderUnsigned(temper(twistValue(m399, m2, m3)), 16) == dx;
    }

    /** Amethyst geode: nextInt(rarity)==0. */
    private static boolean checkSpecialGeode(int ds, int rarity) {
        int mPrev = ds;
        int m1 = 0, m397 = 0;
        for (int i = 1; i < 398; i++) {
            int mCurr = nextInit(mPrev, i);
            if (i == 1) m1 = mCurr;
            else if (i == 397) m397 = mCurr;
            mPrev = mCurr;
        }
        return Integer.remainderUnsigned(temper(twistValue(m397, ds, m1)), rarity) == 0;
    }

    /** Mineshaft (carver RNG): out1 nextFloat() < 0.004, out2 nextInt(80) < max(|cx|,|cz|). */
    private static boolean checkSpecialMineshaft(int w, int cx, int cz, int a, int b) {
        int carver = (cx * a) ^ (cz * b) ^ w;
        int mPrev = carver;
        int m1 = 0, m2 = 0, m3 = 0, m398 = 0, m399 = 0;
        for (int i = 1; i < 400; i++) {
            int mCurr = nextInit(mPrev, i);
            if (i == 1) m1 = mCurr;
            else if (i == 2) m2 = mCurr;
            else if (i == 3) m3 = mCurr;
            else if (i == 398) m398 = mCurr;
            else if (i == 399) m399 = mCurr;
            mPrev = mCurr;
        }
        if (Integer.compareUnsigned(temper(twistValue(m398, m1, m2)), 17179870) >= 0) return false;
        int d = Math.max(Math.abs(cx), Math.abs(cz));
        return Integer.remainderUnsigned(temper(twistValue(m399, m2, m3)), 80) < d;
    }

    /** Legacy Nether Fortress (1.11-1.15, per-region XOR seed, 1/3 gate). */
    private static boolean checkSpecialFortress114(int seedBase, int w, int rx, int rz) {
        int seedF = seedBase ^ w;
        int mPrev = seedF;
        int m1 = 0, m2 = 0, m3 = 0, m4 = 0, m398 = 0, m399 = 0, m400 = 0;
        for (int i = 1; i < 401; i++) {
            int mCurr = nextInit(mPrev, i);
            if (i == 1) m1 = mCurr;
            else if (i == 2) m2 = mCurr;
            else if (i == 3) m3 = mCurr;
            else if (i == 4) m4 = mCurr;
            else if (i == 398) m398 = mCurr;
            else if (i == 399) m399 = mCurr;
            else if (i == 400) m400 = mCurr;
            mPrev = mCurr;
        }
        if (Integer.remainderUnsigned(temper(twistValue(m398, m1, m2)), 3) != 0) return false;
        if (Integer.remainderUnsigned(temper(twistValue(m399, m2, m3)), 8) != rx) return false;
        return Integer.remainderUnsigned(temper(twistValue(m400, m3, m4)), 8) == rz;
    }

    public static boolean checkSpecial(int spType, int seed, int cx, int cz, int dx, int dz) {
        switch (spType) {
            case SP_WELL -> {
                int[] ab = computeDecoAb(seed);
                return checkSpecialWell(decoSeed(seed, cx, cz, SP_WELL_SALT, ab[0], ab[1]), dx, dz);
            }
            case SP_GEODE, SP_GEODE_117 -> {
                int[] ab = computeDecoAb(seed);
                int rarity = spType == SP_GEODE_117 ? SP_GEODE_RARITY_117 : SP_GEODE_RARITY;
                return checkSpecialGeode(decoSeed(seed, cx, cz, SP_GEODE_SALT, ab[0], ab[1]), rarity);
            }
            case SP_MINESHAFT -> {
                int[] ab = computeDecoAb(seed);
                return checkSpecialMineshaft(seed, cx, cz, ab[0], ab[1]);
            }
            case SP_FORTRESS_114 -> {
                return checkSpecialFortress114(cx, seed, dx, dz);
            }
            default -> {
                return false;
            }
        }
    }
}
