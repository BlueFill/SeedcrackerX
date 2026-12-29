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
 * Bedrock Abandoned Mineshaft (carver RNG special structure).
 * Locating chunk: the start-room chunk. This heuristic looks for the rail- and
 * cobweb-filled start room; for an exact coordinate use
 * {@code /seedcracker bedrock add mineshaft <x> <z>}.
 */
public class MineshaftFinder extends BedrockStructureFinder {

    public MineshaftFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0x6B4423);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new MineshaftFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        if (scan.railCount() < 8 || scan.count(Blocks.OAK_PLANKS) < 20 || scan.count(Blocks.COBWEB) < 2) return null;
        if (!scan.isLocalMaximum(BedrockChunkScan::railCount)) return null;
        return sample(BedrockStructure.MINESHAFT, scan, scan.first(Blocks.RAIL, Blocks.POWERED_RAIL, Blocks.DETECTOR_RAIL));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension);
    }
}
