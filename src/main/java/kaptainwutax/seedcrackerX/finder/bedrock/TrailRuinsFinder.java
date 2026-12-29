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
 * Bedrock Trail Ruins (Java LCG placement, 4-chunk origin grid).
 * Locating chunk: the chunk covering the largest area of the ruin.
 */
public class TrailRuinsFinder extends BedrockStructureFinder {

    public TrailRuinsFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0xA0522D);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new TrailRuinsFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        if (scan.count(Blocks.SUSPICIOUS_GRAVEL) < 6) return null;
        if (scan.stoneBrickCount() + scan.count(Blocks.COBBLESTONE) < 10) return null;
        if (!scan.isLocalMaximum(s -> s.count(Blocks.SUSPICIOUS_GRAVEL))) return null;
        return sample(BedrockStructure.TRAIL_RUINS, scan, scan.first(Blocks.SUSPICIOUS_GRAVEL));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension);
    }
}
