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
 * Bedrock Ruined Portal (Overworld / Nether variant).
 * Locating chunk (README): "Chunk where the structure covers the largest chunk
 * area" (4-chunk origin grid). Uses the local maximum of obsidian blocks to pick
 * that chunk.
 */
public class RuinedPortalFinder extends BedrockStructureFinder {

    public RuinedPortalFinder(Level world, ChunkPos chunkPos) {
        super(world, chunkPos, 0x9A32CD);
    }

    public static List<Finder> create(Level world, ChunkPos chunkPos) {
        return List.of(new RuinedPortalFinder(world, chunkPos));
    }

    @Override
    protected BedrockStructureData detect(BedrockChunkScan scan) {
        if (scan.obsidianCount() < 8 || scan.count(Blocks.GLOWSTONE) < 1) return null;
        if (!scan.isLocalMaximum(BedrockChunkScan::obsidianCount)) return null;
        BedrockStructure base = this.isNether(this.world.dimensionType())
                ? BedrockStructure.RUINED_PORTAL_NETHER
                : BedrockStructure.RUINED_PORTAL_OVERWORLD;
        return sample(base, scan, scan.first(Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN));
    }

    @Override
    public boolean isValidDimension(DimensionType dimension) {
        return this.isOverworld(dimension) || this.isNether(dimension);
    }
}
