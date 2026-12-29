package kaptainwutax.seedcrackerX.finder.bedrock;

import kaptainwutax.seedcrackerX.bedrock.BedrockStructure;
import kaptainwutax.seedcrackerX.bedrock.BedrockStructureData;
import kaptainwutax.seedcrackerX.finder.Finder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;

import java.util.List;

/**
 * Bedrock Ocean Ruins.
 * Locating chunk (README): "For a single ruin, take the chunk where it covers
 * the largest chunk area; for a ruin group, take the chunk where the middle ruin
 * covers the largest chunk area" (exact origin chunk, linear spread).
 */
public class OceanRuinsFinder extends BedrockStructureFinder {

    public OceanRuinsFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0x3CB371);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new OceanRuinsFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        if (scan.biome().getCategory() != com.seedfinding.mcbiome.biome.Biome.Category.OCEAN) return null;
        if (scan.stoneBrickCount() < 20) return null;
        if (!scan.isLocalMaximum(BedrockChunkScan::stoneBrickCount)) return null;
        return sample(BedrockStructure.OCEAN_RUINS, scan,
                scan.first(Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension);
    }
}
