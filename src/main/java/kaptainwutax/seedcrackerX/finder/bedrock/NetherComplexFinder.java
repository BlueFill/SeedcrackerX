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
 * Bedrock Nether Fortress / Bastion Remnant (linear spread, exact origin chunk).
 * Reports the chunk with the largest area of Nether Bricks (fortress) or
 * Blackstone with Gold Blocks (bastion) among loaded neighbours.
 */
public class NetherComplexFinder extends BedrockStructureFinder {

    public NetherComplexFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0xC84B25);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new NetherComplexFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        boolean fortress = scan.count(Blocks.NETHER_BRICKS) >= 25
                && scan.count(Blocks.NETHER_BRICK_FENCE) >= 4
                && scan.isLocalMaximum(s -> s.count(Blocks.NETHER_BRICKS));
        boolean bastion = scan.blackstoneCount() >= 60
                && scan.count(Blocks.GOLD_BLOCK) >= 2
                && scan.isLocalMaximum(BedrockChunkScan::blackstoneCount);
        if (!fortress && !bastion) return null;
        return sample(BedrockStructure.NETHER_COMPLEXES, scan,
                scan.first(Blocks.NETHER_BRICKS, Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isNether(dimension);
    }
}
