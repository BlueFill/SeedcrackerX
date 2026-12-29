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
 * Bedrock Village / Zombie Village.
 * Locating chunk (README): "Chunk containing the bell closest to the center of
 * the whole building". Bedrock villages are solved on a 4-chunk origin grid, so
 * the chunk containing the bell is the exact sample the cracker expects.
 */
public class VillageFinder extends BedrockStructureFinder {

    public VillageFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0xDAA520);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new VillageFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        if (scan.villageBlockCount() < 24) return null;
        return sample(BedrockStructure.VILLAGE, scan, scan.first(Blocks.BELL));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension);
    }
}
