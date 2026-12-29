package kaptainwutax.seedcrackerX.finder.bedrock;

import kaptainwutax.seedcrackerX.SeedCracker;
import kaptainwutax.seedcrackerX.bedrock.BedrockStructure;
import kaptainwutax.seedcrackerX.bedrock.BedrockStructureData;
import kaptainwutax.seedcrackerX.bedrock.BedrockVersion;
import kaptainwutax.seedcrackerX.config.Config;
import kaptainwutax.seedcrackerX.finder.Finder;
import kaptainwutax.seedcrackerX.render.Cuboid;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for Bedrock structure finders. These only run in Bedrock mode and
 * report the <b>locating chunk</b> defined in
 * {@code repos/mcbe-seedcracker/cli/README.md} ("Structure Chunk Location Method")
 * rather than a Java structure origin.
 */
public abstract class BedrockStructureFinder extends Finder {

    protected final int color;

    protected BedrockStructureFinder(Level world, ChunkPos chunkPos, int color) {
        super(world, chunkPos);
        this.color = color;
    }

    /** Returns null when this chunk does not contain the structure's locating chunk. */
    protected abstract BedrockStructureData detect(BedrockChunkScan scan);

    @Override
    public List<BlockPos> findInChunk() {
        if (!Config.get().bedrockMode) return new ArrayList<>();
        BedrockChunkScan scan = BedrockChunkScan.of(this.world, this.chunkPos);
        if (scan == null) return new ArrayList<>();
        BedrockStructureData data = detect(scan);
        if (data != null) {
            record(data);
        }
        return new ArrayList<>();
    }

    protected void record(BedrockStructureData data) {
        if (SeedCracker.get().getDataStorage().addBedrockStructureSample(data, true)) {
            int cx = data.chunkX;
            int cz = data.chunkZ;
            BlockPos chunkCenter = new BlockPos(BedrockStructure.centerBlock(cx), 64, BedrockStructure.centerBlock(cz));
            this.cuboids.add(new Cuboid(chunkCenter, ARGB.color(180,
                    (this.color >> 16) & 255, (this.color >> 8) & 255, this.color & 255)));
        }
    }

    /** Resolves the version-specific structure variant and builds a sample at the given locating chunk. */
    protected BedrockStructureData sample(BedrockStructure base, BedrockChunkScan scan, BlockPos landmark) {
        BedrockVersion version = Config.get().getBedrockVersion();
        BedrockStructure resolved = BedrockStructure.forVersion(base, version);
        if (resolved == null || !resolved.isAvailable(version)) return null;
        int chunkX = scan.chunkX;
        int chunkZ = scan.chunkZ;
        if (landmark == null) return null;
        if (resolved == BedrockStructure.AMETHYST_GEODE || resolved == BedrockStructure.GEODE_117) {
            return BedrockStructureData.amethystGeode(chunkX, chunkZ, version);
        }
        BlockPos pos = landmark;
        if (BedrockStructure.chunkOf(pos.getX()) != chunkX || BedrockStructure.chunkOf(pos.getZ()) != chunkZ) {
            pos = new BlockPos(BedrockStructure.centerBlock(chunkX), 64, BedrockStructure.centerBlock(chunkZ));
        }
        return new BedrockStructureData(resolved, chunkX, chunkZ, pos.getX(), pos.getZ());
    }
}
