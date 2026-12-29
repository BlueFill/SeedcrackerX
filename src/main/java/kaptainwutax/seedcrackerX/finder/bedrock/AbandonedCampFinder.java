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
 * Bedrock Abandoned Camp (26.0+, Java LCG placement, 4-chunk origin grid).
 * Locating chunk: the chunk covering the largest area of the camp.
 */
public class AbandonedCampFinder extends BedrockStructureFinder {

    public AbandonedCampFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0xCD853F);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new AbandonedCampFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        if (scan.count(Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE) < 1) return null;
        if (scan.count(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS) < 12 || scan.count(Blocks.COBBLESTONE) < 6) return null;
        if (!scan.isLocalMaximum(s -> s.count(Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE))) return null;
        return sample(BedrockStructure.ABANDONED_CAMP, scan, scan.first(Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension);
    }
}
