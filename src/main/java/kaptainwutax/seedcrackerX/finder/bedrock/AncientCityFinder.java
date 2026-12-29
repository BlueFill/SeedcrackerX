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
 * Bedrock Ancient City.
 * Locating chunk (README): "The two chunks containing the reinforced deepslate
 * portal" (4-chunk origin grid).
 */
public class AncientCityFinder extends BedrockStructureFinder {

    public AncientCityFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0x235789);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new AncientCityFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        return sample(BedrockStructure.ANCIENT_CITY, scan, scan.first(Blocks.REINFORCED_DEEPSLATE));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension);
    }
}
