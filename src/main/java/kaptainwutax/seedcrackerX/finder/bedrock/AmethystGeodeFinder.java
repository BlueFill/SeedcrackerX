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
 * Bedrock Amethyst Geode (decoration RNG special structure).
 * Locating chunk (README): "Chunk where the structure covers the largest chunk
 * area"; the geode center is fixed at (cx*16+4, cz*16+4) of that chunk.
 */
public class AmethystGeodeFinder extends BedrockStructureFinder {

    public AmethystGeodeFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0x9D67D3);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new AmethystGeodeFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        return sample(BedrockStructure.AMETHYST_GEODE, scan, scan.first(Blocks.BUDDING_AMETHYST));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension);
    }
}
