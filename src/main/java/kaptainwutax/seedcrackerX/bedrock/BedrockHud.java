package kaptainwutax.seedcrackerX.bedrock;

import kaptainwutax.seedcrackerX.SeedCracker;
import kaptainwutax.seedcrackerX.config.Config;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Locale;

public final class BedrockHud {
    private static final int PANEL_WIDTH = 230;
    private static final int BAR_WIDTH = 210;

    private BedrockHud() {
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR,
                Identifier.parse("seedcrackerx:bedrock_cracker_status"), BedrockHud::render);
    }

    private static void render(GuiGraphicsExtractor graphics) {
        if (!Config.get().bedrockMode || SeedCracker.get() == null) return;
        BedrockCracker.Status status = SeedCracker.get().getDataStorage().bedrockCracker.getStatus();
        if (!status.started()) return;

        int x = 8;
        int y = 8;
        int height = 76;
        graphics.fill(x - 4, y - 4, x + PANEL_WIDTH, y + height, 0xA0000000);
        graphics.text(Minecraft.getInstance().font, Component.translatable("bedrock.hud.title"), x, y, 0xFFFFFFFF);
        graphics.text(Minecraft.getInstance().font,
                Component.translatable("bedrock.hud.phase", Component.translatable("bedrock.hud.phase." + status.phase()).getString()),
                x, y + 12, 0xFFE0E0E0);

        int barY = y + 26;
        graphics.fill(x, barY, x + BAR_WIDTH, barY + 8, 0xFF404040);
        int filled = (int) (BAR_WIDTH * status.progressPercent() / 100.0);
        if (filled > 0) graphics.fill(x, barY, x + filled, barY + 8, status.running() ? 0xFF55CC55 : 0xFF66AAFF);

        graphics.text(Minecraft.getInstance().font,
                Component.translatable("bedrock.hud.progress", String.format(Locale.ROOT, "%.1f", status.progressPercent()),
                        formatCount(status.checked()), formatCount(status.total())),
                x, y + 38, 0xFFFFFFFF);
        graphics.text(Minecraft.getInstance().font,
                Component.translatable("bedrock.hud.structures", status.structureCount(),
                        status.mtStructureCount(), status.lcgStructureCount()),
                x, y + 50, 0xFFE0E0E0);
        graphics.text(Minecraft.getInstance().font,
                Component.translatable("bedrock.hud.time", formatDuration(status.elapsedMillis()),
                        status.running() ? formatDuration(status.remainingMillis()) : "-"),
                x, y + 62, 0xFFE0E0E0);
    }

    private static String formatCount(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static String formatDuration(long millis) {
        long seconds = Math.max(0, millis / 1000);
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long remainingSeconds = seconds % 60;
        return hours > 0
                ? String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainingSeconds)
                : String.format(Locale.ROOT, "%02d:%02d", minutes, remainingSeconds);
    }
}
