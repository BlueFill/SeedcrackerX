package kaptainwutax.seedcrackerX.finder.bedrock;

import kaptainwutax.seedcrackerX.util.BiomeFixer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One-time block census of a loaded chunk for the Bedrock structure finders.
 * Bedrock structure geometry differs from Java, so the Bedrock finders use
 * distinctive block signatures instead of Java structure piece layouts.
 */
public final class BedrockChunkScan {

    private static final Set<Block> TRACKED = Set.of(
            Blocks.BELL,
            Blocks.REINFORCED_DEEPSLATE,
            Blocks.BUDDING_AMETHYST,
            Blocks.OBSIDIAN,
            Blocks.CRYING_OBSIDIAN,
            Blocks.GLOWSTONE,
            Blocks.STONE_BRICKS,
            Blocks.CRACKED_STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS,
            Blocks.CHISELED_STONE_BRICKS,
            Blocks.DARK_OAK_FENCE,
            Blocks.DARK_OAK_PLANKS,
            Blocks.DARK_OAK_LOG,
            Blocks.CARPET.red(),
            Blocks.CARPET.white(),
            Blocks.HAY_BLOCK,
            Blocks.OAK_PLANKS,
            Blocks.SPRUCE_PLANKS,
            Blocks.OAK_LOG,
            Blocks.RAIL,
            Blocks.POWERED_RAIL,
            Blocks.DETECTOR_RAIL,
            Blocks.COBWEB,
            Blocks.CAMPFIRE,
            Blocks.SOUL_CAMPFIRE,
            Blocks.SUSPICIOUS_GRAVEL,
            Blocks.SUSPICIOUS_SAND,
            Blocks.NETHER_BRICKS,
            Blocks.NETHER_BRICK_FENCE,
            Blocks.GOLD_BLOCK,
            Blocks.BLACKSTONE,
            Blocks.POLISHED_BLACKSTONE,
            Blocks.POLISHED_BLACKSTONE_BRICKS,
            Blocks.BASALT,
            Blocks.COBBLESTONE,
            Blocks.LANTERN,
            Blocks.TORCH,
            Blocks.FARMLAND
    );

    private static final Map<ChunkKey, BedrockChunkScan> CACHE = new ConcurrentHashMap<>();
    private static final int MAX_CACHED = 256;

    public final Level world;
    public final int chunkX;
    public final int chunkZ;
    private final Map<Block, Integer> counts = new IdentityHashMap<>();
    private final Map<Block, BlockPos> firstPositions = new IdentityHashMap<>();
    /** Dark oak fences on an upper floor (y >= 40), typical of the mansion's stair fence. */
    public final int darkOakFenceHigh;

    private BedrockChunkScan(Level world, int chunkX, int chunkZ, ChunkAccess chunk) {
        this.world = world;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        int minY = chunk.getMinY();
        int maxY = minY + chunk.getHeight();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int highFences = 0;

        for (int y = minY; y < maxY; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    pos.set(baseX + x, y, baseZ + z);
                    BlockState state = chunk.getBlockState(pos);
                    if (state.isAir()) continue;
                    Block block = state.getBlock();
                    if (!TRACKED.contains(block)) continue;
                    counts.merge(block, 1, Integer::sum);
                    firstPositions.putIfAbsent(block, pos.immutable());
                    if (block == Blocks.DARK_OAK_FENCE && y >= 40) highFences++;
                }
            }
        }
        this.darkOakFenceHigh = highFences;
    }

    public static synchronized BedrockChunkScan of(Level world, ChunkPos chunkPos) {
        if (world == null || chunkPos == null) return null;
        ChunkKey key = new ChunkKey(world, chunkPos.x(), chunkPos.z());
        BedrockChunkScan cached = CACHE.get(key);
        if (cached != null) return cached;
        ChunkAccess chunk = world.getChunk(chunkPos.x(), chunkPos.z(), ChunkStatus.FULL, false);
        if (chunk == null) return null;
        if (CACHE.size() > MAX_CACHED) CACHE.clear();
        BedrockChunkScan scan = new BedrockChunkScan(world, chunkPos.x(), chunkPos.z(), chunk);
        CACHE.put(key, scan);
        return scan;
    }

    /** Returns the census of a neighbouring chunk when it is already loaded. */
    public BedrockChunkScan neighbor(int dx, int dz) {
        return of(this.world, new ChunkPos(chunkX + dx, chunkZ + dz));
    }

    /** True when this chunk's score is the largest among itself and its 8 neighbours. */
    public boolean isLocalMaximum(java.util.function.ToIntFunction<BedrockChunkScan> score) {
        int own = score.applyAsInt(this);
        if (own <= 0) return false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BedrockChunkScan other = neighbor(dx, dz);
                if (other != null && score.applyAsInt(other) > own) return false;
            }
        }
        return true;
    }

    public int count(Block... blocks) {
        int total = 0;
        for (Block block : blocks) {
            Integer c = counts.get(block);
            if (c != null) total += c;
        }
        return total;
    }

    public BlockPos first(Block... blocks) {
        for (Block block : blocks) {
            BlockPos pos = firstPositions.get(block);
            if (pos != null) return pos;
        }
        return null;
    }

    public com.seedfinding.mcbiome.biome.Biome biome() {
        return BiomeFixer.swap(world.getBiome((chunkX << 4) + 8, 256, (chunkZ << 4) + 8).value());
    }

    public int railCount() {
        return count(Blocks.RAIL, Blocks.POWERED_RAIL, Blocks.DETECTOR_RAIL);
    }

    public int stoneBrickCount() {
        return count(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
                Blocks.MOSSY_STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS);
    }

    public int obsidianCount() {
        return count(Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN);
    }

    public int villageBlockCount() {
        return count(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.HAY_BLOCK,
                Blocks.COBBLESTONE, Blocks.LANTERN, Blocks.TORCH, Blocks.FARMLAND);
    }

    public int mansionWoodCount() {
        return count(Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_LOG);
    }

    public int carpetCount() {
        return count(Blocks.CARPET.red(), Blocks.CARPET.white());
    }

    public int blackstoneCount() {
        return count(Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS);
    }

    private record ChunkKey(Level world, int x, int z) {
    }
}
