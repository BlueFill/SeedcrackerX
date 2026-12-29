package kaptainwutax.seedcrackerX.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.seedfinding.mcfeature.structure.RegionStructure;
import kaptainwutax.seedcrackerX.SeedCracker;
import kaptainwutax.seedcrackerX.config.StructureSave;
import kaptainwutax.seedcrackerX.cracker.DataAddedEvent;
import kaptainwutax.seedcrackerX.cracker.storage.DataStorage;
import kaptainwutax.seedcrackerX.util.FeatureNames;
import kaptainwutax.seedcrackerX.util.Log;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;

public class DataCommand extends ClientCommand {

    @Override
    public String getName() {
        return "data";
    }

    @Override
    public void build(LiteralArgumentBuilder<FabricClientCommandSource> builder) {
        builder.then(literal("clear")
                .executes(this::clear)
        );

        builder.then(literal("bits")
                .executes(this::printBits)
        );

        builder.then(literal("restore")
                .executes(this::restoreData)
        );

        builder.then(literal("list")
                .executes(this::listData)
        );
    }

    public int clear(CommandContext<FabricClientCommandSource> context) {
        SeedCracker.get().reset();

        sendFeedback(Language.getInstance().getOrDefault("data.clearData"), ChatFormatting.GREEN);
        return 0;
    }

    private int printBits(CommandContext<FabricClientCommandSource> context) {
        DataStorage s = SeedCracker.get().getDataStorage();
        String message = Language.getInstance().getOrDefault("data.collectedBits").formatted((int) s.getBaseBits(), (int) s.getWantedBits());
        String message2 = Language.getInstance().getOrDefault("data.collectedLiftingBits").formatted((int) s.getLiftingBits(), 40);
        sendFeedback(message, ChatFormatting.GREEN);
        sendFeedback(message2, ChatFormatting.GREEN);
        // Bedrock summary
        var bedrock = s.getBedrockStructureData();
        if (!bedrock.isEmpty() || kaptainwutax.seedcrackerX.config.Config.get().bedrockMode) {
            sendFeedback(Language.getInstance().getOrDefault("data.bedrockBits").formatted(bedrock.size()), ChatFormatting.AQUA);
        }
        return 0;
    }

    private int listData(CommandContext<FabricClientCommandSource> context) {
        DataStorage s = SeedCracker.get().getDataStorage();
        java.util.List<kaptainwutax.seedcrackerX.cracker.storage.DataStorage.Entry<com.seedfinding.mcfeature.Feature.Data<?>>> entries = new java.util.ArrayList<>(s.baseSeedData.getBaseSet());
        if (entries.isEmpty() && s.getBedrockStructureData().isEmpty()) {
            sendFeedback(Language.getInstance().getOrDefault("data.list.empty"), ChatFormatting.YELLOW);
            return 0;
        }
        if (!entries.isEmpty()) {
            sendFeedback(Language.getInstance().getOrDefault("data.list.title").formatted(entries.size()), ChatFormatting.GOLD);
            for (var e : entries) {
                var d = e.data;
                String name = FeatureNames.get(d.feature);
                int bx = d.chunkX * 16 + 8;
                int bz = d.chunkZ * 16 + 8;
                sendFeedback("- " + name + " | chunk(" + d.chunkX + ", " + d.chunkZ + ") ~ blocks(" + bx + ", " + bz + ")", ChatFormatting.GRAY);
            }
        }
        var bedrock = s.getBedrockStructureData();
        if (!bedrock.isEmpty()) {
            sendFeedback(Language.getInstance().getOrDefault("data.list.bedrockTitle").formatted(bedrock.size()), ChatFormatting.GOLD);
            for (var b : bedrock) {
                sendFeedback("- " + b.structure.displayName + " | chunk(" + b.chunkX + ", " + b.chunkZ + ") ~ blocks(" + b.blockX + ", " + b.blockZ + ")", ChatFormatting.GRAY);
            }
        }
        return 0;
    }

    private int restoreData(CommandContext<FabricClientCommandSource> context) {
        var preloaded = StructureSave.loadStructures();
        if (!preloaded.isEmpty()) {
            for (RegionStructure.Data<?> data : preloaded) {
                SeedCracker.get().getDataStorage().addBaseData(data, DataAddedEvent.POKE_LIFTING);
            }
            Log.warn("data.restoreStructures",preloaded.size());
        } else {
            Log.warn("data.restoreFailed");
        }
        return 0;
    }

}

