package kaptainwutax.seedcrackerX.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import kaptainwutax.seedcrackerX.SeedCracker;
import kaptainwutax.seedcrackerX.bedrock.BedrockVersion;
import kaptainwutax.seedcrackerX.config.Config;
import kaptainwutax.seedcrackerX.util.Log;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class BedrockCommand extends ClientCommand {

    @Override
    public String getName() {
        return "bedrock";
    }

    @Override
    public void build(LiteralArgumentBuilder<FabricClientCommandSource> builder) {
        builder.then(literal("enable").executes(ctx -> setEnabled(true)));
        builder.then(literal("disable").executes(ctx -> setEnabled(false)));
        builder.then(literal("status").executes(this::status));

        for (BedrockVersion v : BedrockVersion.values()) {
            builder.then(literal("version")
                    .then(literal(v.name()).executes(ctx -> setVersion(v))));
        }

        builder.then(literal("crack")
                .executes(this::crack)
                .then(argument("low32", StringArgumentType.word()).executes(this::crackWithLow32)));
        builder.then(literal("stop").executes(this::stop));
        builder.then(literal("list").executes(ctx -> {
            // delegate to data list
            SeedCracker.get().getDataStorage();
            // reuse DataCommand logic by calling command directly is messy; just print here
            var s = SeedCracker.get().getDataStorage();
            var bedrock = s.getBedrockStructureData();
            if (bedrock.isEmpty()) {
                sendFeedback(Log.translate("data.list.empty"), ChatFormatting.YELLOW);
                return 0;
            }
            sendFeedback(Log.translate("data.list.bedrockTitle").formatted(bedrock.size()), ChatFormatting.GOLD);
            for (var b : bedrock) {
                sendFeedback("- " + b.structure.displayName + " | chunk(" + b.chunkX + ", " + b.chunkZ + ") ~ blocks(" + b.blockX + ", " + b.blockZ + ")", ChatFormatting.GRAY);
            }
            return 0;
        }));
    }

    private int setEnabled(boolean enabled) {
        Config.get().bedrockMode = enabled;
        Config.save();
        sendFeedback(Log.translate(enabled ? "bedrock.enabled" : "bedrock.disabled"), enabled ? ChatFormatting.GREEN : ChatFormatting.RED);
        return 0;
    }

    private int setVersion(BedrockVersion v) {
        Config.get().setBedrockVersion(v);
        Config.save();
        sendFeedback(Log.translate("bedrock.versionSet").formatted(v.label), ChatFormatting.AQUA);
        return 0;
    }

    private int status(CommandContext<FabricClientCommandSource> context) {
        Config cfg = Config.get();
        BedrockVersion detectedVersion = cfg.getDetectedBedrockVersion();
        String detected = detectedVersion != null ? detectedVersion.label : Log.translate("settings.bedrockDetected.none");
        sendFeedback(Log.translate("bedrock.status").formatted(cfg.bedrockMode, cfg.getBedrockVersion().label, detected), ChatFormatting.AQUA);
        var data = SeedCracker.get().getDataStorage().getBedrockStructureData();
        sendFeedback(Log.translate("data.bedrockBits").formatted(data.size()), ChatFormatting.GRAY);
        return 0;
    }

    private int crack(CommandContext<FabricClientCommandSource> context) {
        var storage = SeedCracker.get().getDataStorage();
        var data = storage.getBedrockStructureData();
        if (data.isEmpty()) {
            sendFeedback(Log.translate("bedrock.noData"), ChatFormatting.RED);
            return 0;
        }
        BedrockVersion v = Config.get().getBedrockVersion();
        sendFeedback(Log.translate("bedrock.startManual").formatted(data.size(), v.label), ChatFormatting.GREEN);
        storage.bedrockCracker.start(data, v);
        return 0;
    }

    private int crackWithLow32(CommandContext<FabricClientCommandSource> context) {
        String raw = StringArgumentType.getString(context, "low32");
        Integer low32 = parseLow32(raw);
        if (low32 == null) {
            sendFeedback(Log.translate("bedrock.invalidLow32"), ChatFormatting.RED);
            return 1;
        }
        var storage = SeedCracker.get().getDataStorage();
        var data = storage.getBedrockStructureData();
        if (data.isEmpty()) {
            sendFeedback(Log.translate("bedrock.noData"), ChatFormatting.RED);
            return 0;
        }
        BedrockVersion v = Config.get().getBedrockVersion();
        sendFeedback(Log.translate("bedrock.startManual").formatted(data.size(), v.label), ChatFormatting.GREEN);
        storage.bedrockCracker.start(data, v, low32);
        return 0;
    }

    private static Integer parseLow32(String raw) {
        try {
            long value = Long.decode(raw);
            if (value < Integer.MIN_VALUE || value > 0xFFFFFFFFL) return null;
            return (int) value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int stop(CommandContext<FabricClientCommandSource> context) {
        SeedCracker.get().getDataStorage().bedrockCracker.stop();
        sendFeedback(Log.translate("bedrock.stopped"), ChatFormatting.YELLOW);
        return 0;
    }
}
