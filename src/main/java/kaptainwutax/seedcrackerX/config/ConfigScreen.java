package kaptainwutax.seedcrackerX.config;

import com.seedfinding.mccore.version.MCVersion;
import kaptainwutax.seedcrackerX.SeedCracker;
import kaptainwutax.seedcrackerX.command.DatabaseCommand;
import kaptainwutax.seedcrackerX.cracker.HashedSeedData;
import kaptainwutax.seedcrackerX.finder.Finder;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.DropdownMenuBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;


public class ConfigScreen {

    private static final Config config = Config.get();

    private ArrayList<MCVersion> getSupportedVersions() {
        ArrayList<MCVersion> newerVersions = new ArrayList<>();
        for (MCVersion version : MCVersion.values()) {
            if (version.isOlderThan(MCVersion.v1_8)) continue;
            newerVersions.add(version);
        }
        return newerVersions;
    }

    private MCVersion mcVersionFromString(String version) {
        MCVersion mcVersion = MCVersion.fromString(version);
        if (mcVersion == null) return MCVersion.latest();
        return mcVersion;
    }

    public Screen getConfigScreenByCloth(Screen parent) {

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("title"))
                .setDefaultBackgroundTexture(Identifier.parse("minecraft:textures/block/blackstone.png"))
                .setTransparentBackground(true);
        ConfigEntryBuilder eb = builder.entryBuilder();

        //=============================CONFIG========================
        ConfigCategory settings = builder.getOrCreateCategory(Component.translatable("settings"));

        settings.addEntry(eb.startBooleanToggle(Component.translatable("settings.active"), config.active).setSaveConsumer(val -> config.active = val).build());
        settings.addEntry(eb.startBooleanToggle(Component.translatable("settings.database"), config.databaseSubmits)
                .setSaveConsumer(val -> config.databaseSubmits = val).build());
        settings.addEntry(eb.startBooleanToggle(Component.translatable("settings.hideNameDatabase"), config.anonymusSubmits).setSaveConsumer(val -> config.anonymusSubmits = val).build());
        settings.addEntry(eb.startTextDescription(Component.translatable("settings.openDatabase").withStyle(s -> s
                .withClickEvent(new ClickEvent.OpenUrl(DatabaseCommand.DATABASE_URL))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal("google sheet")))
                .withColor(ChatFormatting.BLUE)
                .withUnderlined(true)
                .withItalic(true)))
                .build());
        settings.addEntry(eb.startDropdownMenu(Component.translatable("settings.version"), DropdownMenuBuilder.TopCellElementBuilder.of(config.getVersion(), this::mcVersionFromString))
                .setSelections(getSupportedVersions())
                .setSuggestionMode(false)
                .setDefaultValue(config.getVersion())
                .setSaveConsumer(config::setVersion)
                .build());

        settings.addEntry(eb.startTextDescription(Component.translatable("settings.bedrock").withStyle(ChatFormatting.GOLD)).build());
        settings.addEntry(eb.startBooleanToggle(Component.translatable("settings.bedrockMode"), config.bedrockMode)
                .setTooltip(Component.translatable("settings.bedrockMode.tooltip"))
                .setSaveConsumer(val -> config.bedrockMode = val).build());
        settings.addEntry(eb.startDropdownMenu(Component.translatable("settings.bedrockVersion"),
                DropdownMenuBuilder.TopCellElementBuilder.of(config.getBedrockVersion(), kaptainwutax.seedcrackerX.bedrock.BedrockVersion::fromString))
                .setSelections(kaptainwutax.seedcrackerX.bedrock.BedrockVersion.supported())
                .setSuggestionMode(false)
                .setDefaultValue(config.getBedrockVersion())
                .setSaveConsumer(config::setBedrockVersion)
                .build());
        kaptainwutax.seedcrackerX.bedrock.BedrockVersion detected = config.getDetectedBedrockVersion();
        String detectedStr = detected != null ? detected.label : Component.translatable("settings.bedrockDetected.none").getString();
        settings.addEntry(eb.startTextDescription(Component.translatable("settings.bedrockDetected", detectedStr)).build());

        settings.addEntry(eb.startTextDescription(Component.literal("==============")).build());

        settings.addEntry(eb.startTextDescription(Component.translatable("settings.visuals")).build());
        settings.addEntry(eb.startEnumSelector(Component.translatable("settings.outline"), Config.RenderType.class, config.render).setSaveConsumer(val -> config.render = val).build());

        settings.addEntry(eb.startTextDescription(Component.literal("==============")).build());

        settings.addEntry(eb.startTextDescription((Component.translatable("settings.finderToggles"))).build());
        for (Finder.Type finder : Finder.Type.values()) {
            settings.addEntry(eb.startBooleanToggle(Component.translatable(finder.nameKey), finder.enabled.get()).setSaveConsumer(val -> finder.enabled.set(val)).build());
        }

        settings.addEntry(eb.startTextDescription(Component.literal("==============")).build());

        settings.addEntry(eb.startBooleanToggle(Component.translatable("settings.antiXrayMode"), config.antiXrayBypass).setSaveConsumer(val -> config.antiXrayBypass = val).build());
        settings.addEntry(eb.startTextDescription(Component.translatable("settings.antiAntiXrayExplained")).build());

        //=============================INFO========================
        ConfigCategory info = builder.getOrCreateCategory(Component.translatable("info"));
        //Clear data
        info.addEntry(eb.startBooleanToggle(Component.translatable("info.clearData"), false).setSaveConsumer(val -> {
            if (val) {
                SeedCracker.get().reset();
            }
        }).build());
        //List worldseeds
        Set<Long> worldSeeds = SeedCracker.get().getDataStorage().getTimeMachine().worldSeeds;
        if (!worldSeeds.isEmpty()) {
            SubCategoryBuilder world = eb.startSubCategory(Component.translatable("info.worldSeeds"));
            for (long worldSeed : worldSeeds) {
                world.add(eb.startTextField(Component.literal(""), String.valueOf(worldSeed)).build());
            }
            info.addEntry(world.setExpanded(true).build());
        } else {
            info.addEntry(eb.startTextDescription(Component.translatable("info.noWorldSeeds")).build());
        }
        //List structureseeds
        Set<Long> structureSeeds = SeedCracker.get().getDataStorage().getTimeMachine().structureSeeds;
        if (!structureSeeds.isEmpty()) {
            SubCategoryBuilder struc = eb.startSubCategory(Component.translatable("info.structureSeeds"));
            for (long structureSeed : structureSeeds) {
                struc.add(eb.startTextField(Component.literal(""), String.valueOf(structureSeed)).build());
            }
            info.addEntry(struc.setExpanded(true).build());
        } else {
            info.addEntry(eb.startTextDescription(Component.translatable("info.noStructureSeeds")).build());
        }

        var bedrockCracker = SeedCracker.get().getDataStorage().bedrockCracker;
        var bedrockStatus = bedrockCracker.getStatus();
        int storedBedrockSamples = SeedCracker.get().getDataStorage().getBedrockStructureData().size();
        info.addEntry(eb.startTextDescription(Component.translatable("bedrock.ui.status",
                Component.translatable("bedrock.hud.phase." + bedrockStatus.phase()).getString(),
                bedrockStatus.structureCount(), storedBedrockSamples)).build());
        info.addEntry(eb.startTextDescription(Component.translatable("bedrock.ui.start")
                .withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
                        .withClickEvent(new ClickEvent.RunCommand("/seedcracker bedrock crack"))
                        .withHoverEvent(new HoverEvent.ShowText(Component.translatable("bedrock.ui.start.tooltip")))))
                .build());
        info.addEntry(eb.startTextDescription(Component.translatable("bedrock.ui.restart")
                .withStyle(s -> s.withColor(ChatFormatting.YELLOW).withUnderlined(true)
                        .withClickEvent(new ClickEvent.RunCommand("/seedcracker bedrock restart"))
                        .withHoverEvent(new HoverEvent.ShowText(Component.translatable("bedrock.ui.restart.tooltip")))))
                .build());
        info.addEntry(eb.startTextDescription(Component.translatable("bedrock.ui.stop")
                .withStyle(s -> s.withColor(ChatFormatting.RED).withUnderlined(true)
                        .withClickEvent(new ClickEvent.RunCommand("/seedcracker bedrock stop"))
                        .withHoverEvent(new HoverEvent.ShowText(Component.translatable("bedrock.ui.stop.tooltip")))))
                .build());

        // Scanned structures
        var scanned = new java.util.ArrayList<>(SeedCracker.get().getDataStorage().baseSeedData.getBaseSet());
        if (scanned.isEmpty()) {
            info.addEntry(eb.startTextDescription(Component.translatable("data.list.empty")).build());
        } else {
            SubCategoryBuilder scannedCat = eb.startSubCategory(Component.translatable("data.list.title").append(Component.literal(" (" + scanned.size() + ")")));
            for (var e : scanned) {
                var d = e.data;
                String name = kaptainwutax.seedcrackerX.util.FeatureNames.get(d.feature);
                int bx = d.chunkX * 16 + 8;
                int bz = d.chunkZ * 16 + 8;
                scannedCat.add(eb.startTextDescription(Component.literal(name + " @ chunk(" + d.chunkX + ", " + d.chunkZ + ") ~ blocks(" + bx + ", " + bz + ")")).build());
            }
            info.addEntry(scannedCat.setExpanded(false).build());
        }

        // Bedrock scanned structures
        var bedrock = SeedCracker.get().getDataStorage().getBedrockStructureData();
        if (!bedrock.isEmpty()) {
            SubCategoryBuilder bedrockCat = eb.startSubCategory(Component.translatable("data.list.bedrockTitle").append(Component.literal(" (" + bedrock.size() + ")")));
            for (var b : bedrock) {
                bedrockCat.add(eb.startTextDescription(Component.literal(b.structure.displayName + " @ chunk(" + b.chunkX + ", " + b.chunkZ + ") ~ blocks(" + b.blockX + ", " + b.blockZ + ")")).build());
            }
            info.addEntry(bedrockCat.setExpanded(false).build());
        }

        if (config.debug) {
            //List pillarseeds
            List<Integer> pillarSeeds = SeedCracker.get().getDataStorage().getTimeMachine().pillarSeeds;
            if (pillarSeeds != null) {
                SubCategoryBuilder pillar = eb.startSubCategory(Component.translatable("info.pillarSeeds"));
                for (long structureSeed : pillarSeeds) {
                    pillar.add(eb.startTextField(Component.literal(""), String.valueOf(structureSeed)).build());
                }
                info.addEntry(pillar.setExpanded(true).build());
            } else {
                info.addEntry(eb.startTextDescription(Component.translatable("info.noPillarSeeds")).build());
            }
            //Hashed seed
            HashedSeedData hashedSeed = SeedCracker.get().getDataStorage().hashedSeedData;
            if (hashedSeed != null) {
                info.addEntry(eb.startTextField(Component.translatable("info.hashedSeed"), String.valueOf(hashedSeed.getHashedSeed())).build());
            } else {
                info.addEntry(eb.startTextDescription(Component.translatable("info.noHashedSeed")).build());
            }
        }

        builder.setSavingRunnable(Config::save);

        return builder.build();

    }
}
