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
 * Bedrock Woodland Mansion.
 * Locating chunk (README): "Chunk where the fence containing the second-floor
 * stairs covers the largest area" — approximated by the local maximum of upper
 * dark-oak fences inside the mansion. For an exact coordinate use
 * {@code /seedcracker bedrock add mansion <x> <z>}.
 */
public class MansionFinder extends BedrockStructureFinder {

    public MansionFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0x8B4513);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new MansionFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        if (scan.darkOakFenceHigh < 8 || scan.mansionWoodCount() < 120 || scan.carpetCount() < 4) return null;
        if (!scan.isLocalMaximum(s -> s.darkOakFenceHigh)) return null;
        return sample(BedrockStructure.MANSION, scan, scan.first(Blocks.DARK_OAK_FENCE));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension);
    }
}
