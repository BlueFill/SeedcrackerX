package kaptainwutax.seedcrackerX.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import kaptainwutax.seedcrackerX.SeedCracker;
import kaptainwutax.seedcrackerX.util.Log;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;

import java.nio.file.Path;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class ImportCommand extends ClientCommand {

    @Override
    public String getName() {
        return "import";
    }

    @Override
    public void build(LiteralArgumentBuilder<FabricClientCommandSource> builder) {
        builder.then(argument("path", StringArgumentType.greedyString()).executes(this::run));
    }

    private int run(CommandContext<FabricClientCommandSource> context) {
        String raw = StringArgumentType.getString(context, "path");
        Path path;
        try {
            path = DataFileStore.resolve(raw);
            DataFileStore.Result result = DataFileStore.importFile(path, SeedCracker.get().getDataStorage());
            sendFeedback(Log.translate("import.success").formatted(
                    result.javaLoaded, result.bedrockLoaded, path, result.skipped), ChatFormatting.GREEN);
        } catch (Exception e) {
            SeedCracker.LOGGER.error("Failed to import SeedCrackerX data", e);
            String reason = e.getMessage() != null ? e.getMessage() : e.toString();
            sendFeedback(Log.translate("import.error").formatted(reason), ChatFormatting.RED);
            return 1;
        }
        return 0;
    }
}
