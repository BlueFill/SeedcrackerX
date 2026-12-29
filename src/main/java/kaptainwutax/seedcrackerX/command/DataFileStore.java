package kaptainwutax.seedcrackerX.command;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.seedfinding.mcfeature.decorator.DesertWell;
import com.seedfinding.mcfeature.structure.RegionStructure;
import com.seedfinding.mcfeature.structure.Structure;
import kaptainwutax.seedcrackerX.Features;
import kaptainwutax.seedcrackerX.bedrock.BedrockStructure;
import kaptainwutax.seedcrackerX.bedrock.BedrockStructureData;
import kaptainwutax.seedcrackerX.config.Config;
import kaptainwutax.seedcrackerX.cracker.DataAddedEvent;
import kaptainwutax.seedcrackerX.cracker.storage.DataStorage;
import kaptainwutax.seedcrackerX.util.FeatureNames;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Export/import of collected SeedCrackerX scan data as a versioned UTF-8 JSON file
 * with the {@code .scx} extension. Both Java structures and Bedrock structure
 * samples are stored so scans can be continued on another session or machine.
 */
public final class DataFileStore {
    public static final String EXTENSION = ".scx";
    private static final String FORMAT = "seedcrackerx";
    private static final int VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private DataFileStore() {
    }

    /** Resolves ~ and adds the default extension when the path has none. */
    public static Path resolve(String input) {
        String s = input.trim();
        if (s.equals("~") || s.startsWith("~/") || s.startsWith("~\\")) {
            s = System.getProperty("user.home") + s.substring(1);
        }
        Path path = Path.of(s).toAbsolutePath();
        String fileName = path.getFileName() == null ? "" : path.getFileName().toString();
        if (!fileName.contains(".")) {
            path = path.resolveSibling(fileName + EXTENSION);
        }
        return path;
    }

    public static class JavaEntry {
        String feature;
        int chunkX;
        int chunkZ;
        int blockX;
        int blockZ;
    }

    public static class BedrockEntry {
        String structure;
        int chunkX;
        int chunkZ;
        int blockX;
        int blockZ;
        int dx;
        int dz;
    }

    public static class FileData {
        String format = FORMAT;
        int version = VERSION;
        boolean bedrockMode;
        String bedrockVersion;
        List<JavaEntry> javaStructures = new ArrayList<>();
        List<BedrockEntry> bedrockStructures = new ArrayList<>();
        int skippedDecorators;
    }

    public static class Result {
        public int javaLoaded;
        public int bedrockLoaded;
        public int skipped;
    }

    public static int export(Path path, DataStorage storage) throws IOException {
        // Make sure recently scheduled data is included too.
        storage.baseSeedData.dump();
        FileData file = new FileData();
        Config cfg = Config.get();
        file.bedrockMode = cfg.bedrockMode;
        file.bedrockVersion = cfg.bedrockVersion;

        Set<DataStorage.Entry<com.seedfinding.mcfeature.Feature.Data<?>>> base = storage.baseSeedData.getBaseSet();
        synchronized (base) {
            for (DataStorage.Entry<com.seedfinding.mcfeature.Feature.Data<?>> entry : base) {
                var data = entry.data;
                if (data.feature instanceof Structure) {
                    JavaEntry e = new JavaEntry();
                    e.feature = FeatureNames.get(data.feature);
                    e.chunkX = data.chunkX;
                    e.chunkZ = data.chunkZ;
                    e.blockX = data.chunkX * 16 + 8;
                    e.blockZ = data.chunkZ * 16 + 8;
                    file.javaStructures.add(e);
                } else if (data instanceof DesertWell.Data well) {
                    JavaEntry e = new JavaEntry();
                    e.feature = FeatureNames.get(data.feature);
                    e.chunkX = data.chunkX;
                    e.chunkZ = data.chunkZ;
                    e.blockX = (data.chunkX << 4) + well.offsetX;
                    e.blockZ = (data.chunkZ << 4) + well.offsetZ;
                    file.javaStructures.add(e);
                } else {
                    file.skippedDecorators++;
                }
            }
        }

        for (BedrockStructureData bd : storage.getBedrockStructureData()) {
            BedrockEntry e = new BedrockEntry();
            e.structure = bd.structure.name();
            e.chunkX = bd.chunkX;
            e.chunkZ = bd.chunkZ;
            e.blockX = bd.blockX;
            e.blockZ = bd.blockZ;
            e.dx = bd.dx;
            e.dz = bd.dz;
            file.bedrockStructures.add(e);
        }

        Path parent = path.getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.writeString(path, GSON.toJson(file), StandardCharsets.UTF_8);
        return file.javaStructures.size() + file.bedrockStructures.size();
    }

    public static Result importFile(Path path, DataStorage storage) throws IOException {
        String json = Files.readString(path, StandardCharsets.UTF_8);
        FileData file = GSON.fromJson(json, FileData.class);
        if (file == null || !FORMAT.equals(file.format)) {
            throw new IOException("not a SeedCrackerX .scx file");
        }
        Result result = new Result();

        if (file.javaStructures != null) {
            for (JavaEntry e : file.javaStructures) {
                if (e == null || e.feature == null) continue;
                String name = normalize(e.feature);
                if ("desert_well".equals(name) && Features.DESERT_WELL != null) {
                    if (storage.addBaseData(Features.DESERT_WELL.at(e.blockX, e.blockZ),
                            DataAddedEvent.POKE_STRUCTURES, false)) {
                        result.javaLoaded++;
                    }
                    continue;
                }
                RegionStructure<?, ?> structure = findStructure(name);
                if (structure != null && storage.addBaseData(structure.at(e.chunkX, e.chunkZ),
                        DataAddedEvent.POKE_LIFTING, false)) {
                    result.javaLoaded++;
                } else {
                    result.skipped++;
                }
            }
        }

        if (file.bedrockStructures != null) {
            for (BedrockEntry e : file.bedrockStructures) {
                if (e == null) continue;
                BedrockStructure s = BedrockStructure.byName(e.structure);
                if (s == null) {
                    result.skipped++;
                    continue;
                }
                BedrockStructureData bd = new BedrockStructureData(s, e.chunkX, e.chunkZ,
                        e.blockX, e.blockZ, e.dx, e.dz);
                if (storage.addBedrockStructureData(bd)) {
                    result.bedrockLoaded++;
                }
            }
        }
        return result;
    }

    private static RegionStructure<?, ?> findStructure(String name) {
        for (RegionStructure<?, ?> s : Features.STRUCTURE_TYPES) {
            if (normalize(FeatureNames.get(s)).equals(name)) return s;
        }
        return null;
    }

    private static String normalize(String name) {
        String n = name.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch (n) {
            case "desert_temple" -> "desert_pyramid";
            case "jungle_temple" -> "jungle_pyramid";
            case "ocean_monument" -> "monument";
            case "trial_chamber" -> "trial_chambers";
            default -> n;
        };
    }
}
