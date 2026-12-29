package kaptainwutax.seedcrackerX.cracker.storage;

import com.seedfinding.mccore.version.MCVersion;
import com.seedfinding.mcfeature.Feature;
import com.seedfinding.mcfeature.decorator.DesertWell;
import com.seedfinding.mcfeature.decorator.EndGateway;
import com.seedfinding.mcfeature.structure.BuriedTreasure;
import com.seedfinding.mcfeature.structure.OldStructure;
import com.seedfinding.mcfeature.structure.PillagerOutpost;
import com.seedfinding.mcfeature.structure.Shipwreck;
import com.seedfinding.mcfeature.structure.Structure;
import com.seedfinding.mcfeature.structure.TriangularStructure;
import com.seedfinding.mcfeature.structure.UniformStructure;
import kaptainwutax.seedcrackerX.config.ConfigScreen;
import kaptainwutax.seedcrackerX.cracker.BiomeData;
import kaptainwutax.seedcrackerX.cracker.DataAddedEvent;
import kaptainwutax.seedcrackerX.cracker.HashedSeedData;
import kaptainwutax.seedcrackerX.cracker.PillarData;
import kaptainwutax.seedcrackerX.cracker.decorator.Decorator;
import kaptainwutax.seedcrackerX.cracker.decorator.DeepDungeon;
import kaptainwutax.seedcrackerX.cracker.decorator.Dungeon;
import kaptainwutax.seedcrackerX.cracker.decorator.EmeraldOre;
import kaptainwutax.seedcrackerX.cracker.decorator.WarpedFungus;
import kaptainwutax.seedcrackerX.finder.BlockUpdateQueue;
import kaptainwutax.seedcrackerX.util.FeatureNames;
import kaptainwutax.seedcrackerX.bedrock.BedrockCracker;
import kaptainwutax.seedcrackerX.bedrock.BedrockStructureData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import java.util.Comparator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class DataStorage {

    public static final Comparator<Entry<Feature.Data<?>>> SEED_DATA_COMPARATOR = (s1, s2) -> {
        boolean isStructure1 = s1.data.feature instanceof Structure;
        boolean isStructure2 = s2.data.feature instanceof Structure;

        //Structures always come before decorators.
        if (isStructure1 != isStructure2) {
            return isStructure2 ? 1 : -1;
        }

        if (s1.equals(s2)) {
            return 0;
        }

        double diff = getBits(s2.data.feature, false) - getBits(s1.data.feature, false);
        return diff == 0 ? 1 : (int) Math.signum(diff);
    };
    public ScheduledSet<Entry<Feature.Data<?>>> baseSeedData = new ScheduledSet<>(SEED_DATA_COMPARATOR);
    public HashedSeedData hashedSeedData = null;
    public BlockUpdateQueue blockUpdateQueue = new BlockUpdateQueue();
    public boolean openGui = false;
    protected TimeMachine timeMachine = new TimeMachine(this);
    protected Set<Consumer<DataStorage>> scheduledData = ConcurrentHashMap.newKeySet();
    protected PillarData pillarData = null;
    protected ScheduledSet<Entry<BiomeData>> biomeSeedData = new ScheduledSet<>(null);

    // Bedrock (MCBE) mode
    public final List<BedrockStructureData> bedrockStructureData = Collections.synchronizedList(new ArrayList<>());
    public final BedrockCracker bedrockCracker = new BedrockCracker();

    public static double getBits(Feature<?, ?> feature, boolean decorators18) {
        if (feature instanceof UniformStructure<?> s) {
            return Math.log(s.getOffset() * s.getOffset()) / Math.log(2);
        } else if (feature instanceof TriangularStructure<?> s) {
            return Math.log(s.getPeak() * s.getPeak()) / Math.log(2);
        }
        if (!decorators18 && feature instanceof Decorator && feature.getVersion().isNewerThan(MCVersion.v1_17_1))
            return 0;
        if (feature instanceof BuriedTreasure) return Math.log(100) / Math.log(2);
        if (feature instanceof DesertWell) return Math.log(1000 * 16 * 16) / Math.log(2);
        if (feature instanceof Dungeon) return Math.log(256 * 16 * 16 * 0.125D) / Math.log(2);
        if (feature instanceof DeepDungeon) return Math.log(58 * 16 * 16 * 0.25D) / Math.log(2);
        if (feature instanceof EmeraldOre) return Math.log(28 * 16 * 16 * 0.5D) / Math.log(2);
        if (feature instanceof EndGateway) return Math.log(700 * 16 * 16 * 7) / Math.log(2);
        if (feature instanceof WarpedFungus) return 0;

        throw new UnsupportedOperationException("go do implement bits count for " + FeatureNames.get(feature) + " you fool");
    }

    public void tick() {
        if (openGui) {
            ConfigScreen configscreen = new ConfigScreen();
            Screen screen = configscreen.getConfigScreenByCloth(Minecraft.getInstance().gui.screen());
            Minecraft.getInstance().gui.setScreen(screen);
            openGui = false;
        }
        if (!this.timeMachine.isRunning) {
            this.baseSeedData.dump();
            this.biomeSeedData.dump();
            blockUpdateQueue.tick();

            this.timeMachine.isRunning = true;

            this.timeMachine.SERVICE.submit(() -> {
                try {
                    this.scheduledData.removeIf(c -> {
                        c.accept(this);
                        return true;
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }

                this.timeMachine.isRunning = false;
            });
        }
    }

    public synchronized boolean addPillarData(PillarData data, DataAddedEvent event) {
        boolean isAdded = this.pillarData == null;

        if (isAdded && data != null) {
            this.pillarData = data;
            this.schedule(event::onDataAdded);
        }

        return isAdded;
    }

    public synchronized boolean addBaseData(Feature.Data<?> data, DataAddedEvent event) {
        return addBaseData(data, event, true);
    }

    public synchronized boolean addBaseData(Feature.Data<?> data, DataAddedEvent event, boolean log) {
        Entry<Feature.Data<?>> e = new Entry<>(data, event);

        if (this.baseSeedData.contains(e)) {
            return false;
        }

        this.baseSeedData.scheduleAdd(e);
        this.schedule(event::onDataAdded);

        if (log) {
            // Chat log: found structure + progress
            String name = FeatureNames.get(data.feature);
            int bx = data.chunkX * 16 + 8;
            int bz = data.chunkZ * 16 + 8;
            kaptainwutax.seedcrackerX.util.Log.warn("data.foundStructure",
                    name, data.chunkX, data.chunkZ, bx, bz);
            logMissing();
        }

        // Bedrock mode: collect matching structure data
        captureBedrockCandidate(data, log);
        return true;
    }

    public synchronized boolean addBiomeData(BiomeData data, DataAddedEvent event) {
        Entry<BiomeData> e = new Entry<>(data, event);

        if (this.biomeSeedData.contains(e)) {
            return false;
        }

        this.biomeSeedData.scheduleAdd(e);
        this.schedule(event::onDataAdded);
        return true;
    }

    public synchronized boolean addHashedSeedData(HashedSeedData data, DataAddedEvent event) {
        if (this.hashedSeedData == null || this.hashedSeedData.getHashedSeed() != data.getHashedSeed()) {
            this.hashedSeedData = data;
            this.schedule(event::onDataAdded);
            return true;
        }

        return false;
    }

    public void schedule(Consumer<DataStorage> consumer) {
        this.scheduledData.add(consumer);
    }

    public TimeMachine getTimeMachine() {
        return this.timeMachine;
    }

    public double getBaseBits() {
        double bits = 0.0D;

        for (Entry<Feature.Data<?>> e : this.baseSeedData) {
            if (!(e.data.feature instanceof PillagerOutpost)) {
                bits += getBits(e.data.feature, false);
            }
        }
        return bits;
    }

    public double getLiftingBits() {
        double bits = 0.0D;

        for (Entry<Feature.Data<?>> e : this.baseSeedData) {
            if (e.data.feature instanceof OldStructure structure) {
                bits += Math.log(structure.getOffset() * structure.getOffset()) / Math.log(2);
            } else if (e.data.feature instanceof Shipwreck shipwreck) {
                bits += Math.log(shipwreck.getOffset() * shipwreck.getOffset()) / Math.log(2);
            }
        }
        return bits;
    }

    public double getDecoratorBits() {
        double bits = 0.0D;

        for (Entry<Feature.Data<?>> e : this.baseSeedData) {
            if (e.data.feature instanceof Decorator decorator) {
                bits += getBits(decorator, true);
            }
        }
        return bits;
    }

    public double getWantedBits() {
        return 32.0D;
    }

    public boolean notEnoughBiomeData() {
        return this.biomeSeedData.size() < 7;
    }

    private void logMissing() {
        double bits = getBaseBits();
        double wanted = getWantedBits();
        if (bits < wanted) {
            kaptainwutax.seedcrackerX.util.Log.warn("data.progressBits", (int) bits, (int) wanted, (int) Math.max(0, wanted - bits));
        }
        double lift = getLiftingBits();
        if (lift < 40.0D) {
            kaptainwutax.seedcrackerX.util.Log.warn("data.progressLiftBits", (int) lift, 40, (int) Math.max(0, 40 - lift));
        }
    }

    private static final java.util.Map<String, kaptainwutax.seedcrackerX.finder.Finder.Type> FEATURE_TO_FINDER_TYPE =
            java.util.Map.ofEntries(
                    java.util.Map.entry("buried_treasure", kaptainwutax.seedcrackerX.finder.Finder.Type.BURIED_TREASURE),
                    java.util.Map.entry("desert_pyramid", kaptainwutax.seedcrackerX.finder.Finder.Type.DESERT_TEMPLE),
                    java.util.Map.entry("desert_temple", kaptainwutax.seedcrackerX.finder.Finder.Type.DESERT_TEMPLE),
                    java.util.Map.entry("end_city", kaptainwutax.seedcrackerX.finder.Finder.Type.END_CITY),
                    java.util.Map.entry("jungle_pyramid", kaptainwutax.seedcrackerX.finder.Finder.Type.JUNGLE_TEMPLE),
                    java.util.Map.entry("jungle_temple", kaptainwutax.seedcrackerX.finder.Finder.Type.JUNGLE_TEMPLE),
                    java.util.Map.entry("monument", kaptainwutax.seedcrackerX.finder.Finder.Type.MONUMENT),
                    java.util.Map.entry("ocean_monument", kaptainwutax.seedcrackerX.finder.Finder.Type.MONUMENT),
                    java.util.Map.entry("swamp_hut", kaptainwutax.seedcrackerX.finder.Finder.Type.SWAMP_HUT),
                    java.util.Map.entry("shipwreck", kaptainwutax.seedcrackerX.finder.Finder.Type.SHIPWRECK),
                    java.util.Map.entry("pillager_outpost", kaptainwutax.seedcrackerX.finder.Finder.Type.PILLAGER_OUTPOST),
                    java.util.Map.entry("igloo", kaptainwutax.seedcrackerX.finder.Finder.Type.IGLOO),
                    java.util.Map.entry("desert_well", kaptainwutax.seedcrackerX.finder.Finder.Type.DESERT_WELL),
                    java.util.Map.entry("mansion", kaptainwutax.seedcrackerX.finder.Finder.Type.MANSION),
                    java.util.Map.entry("woodland_mansion", kaptainwutax.seedcrackerX.finder.Finder.Type.MANSION),
                    java.util.Map.entry("village", kaptainwutax.seedcrackerX.finder.Finder.Type.VILLAGE),
                    java.util.Map.entry("ancient_city", kaptainwutax.seedcrackerX.finder.Finder.Type.ANCIENT_CITY),
                    java.util.Map.entry("ocean_ruin", kaptainwutax.seedcrackerX.finder.Finder.Type.OCEAN_RUINS),
                    java.util.Map.entry("ocean_ruins", kaptainwutax.seedcrackerX.finder.Finder.Type.OCEAN_RUINS),
                    java.util.Map.entry("ruined_portal", kaptainwutax.seedcrackerX.finder.Finder.Type.RUINED_PORTAL),
                    java.util.Map.entry("trial_chamber", kaptainwutax.seedcrackerX.finder.Finder.Type.TRIAL_CHAMBERS),
                    java.util.Map.entry("trial_chambers", kaptainwutax.seedcrackerX.finder.Finder.Type.TRIAL_CHAMBERS),
                    java.util.Map.entry("trail_ruins", kaptainwutax.seedcrackerX.finder.Finder.Type.TRAIL_RUINS),
                    java.util.Map.entry("abandoned_camp", kaptainwutax.seedcrackerX.finder.Finder.Type.ABANDONED_CAMP)
            );

    private void captureBedrockCandidate(Feature.Data<?> data, boolean log) {
        kaptainwutax.seedcrackerX.config.Config cfg = kaptainwutax.seedcrackerX.config.Config.get();
        if (cfg == null || !cfg.bedrockMode) return;
        kaptainwutax.seedcrackerX.bedrock.BedrockVersion version = cfg.getBedrockVersion();
        kaptainwutax.seedcrackerX.bedrock.BedrockStructureData bd = null;

        if (data instanceof DesertWell.Data well) {
            bd = kaptainwutax.seedcrackerX.bedrock.BedrockStructureData.desertWell(
                    well.chunkX, well.chunkZ, well.offsetX, well.offsetZ);
        } else {
            // Map the Java feature name explicitly to a Bedrock structure, respecting the chosen version.
            String name = FeatureNames.get(data.feature).toLowerCase(java.util.Locale.ROOT);
            kaptainwutax.seedcrackerX.finder.Finder.Type type = FEATURE_TO_FINDER_TYPE.get(name);
            if (type != null) {
                bd = kaptainwutax.seedcrackerX.bedrock.BedrockStructureData.from(
                        type, version, data.chunkX, data.chunkZ,
                        kaptainwutax.seedcrackerX.bedrock.BedrockStructure.centerBlock(data.chunkX),
                        kaptainwutax.seedcrackerX.bedrock.BedrockStructure.centerBlock(data.chunkZ));
            }
        }

        recordBedrockSample(bd, version, log);
    }

    /** Registers a Bedrock structure sample from a dedicated Bedrock finder or the bedrock add command. */
    public boolean addBedrockStructureSample(kaptainwutax.seedcrackerX.bedrock.BedrockStructure structure,
                                             int chunkX, int chunkZ, boolean log) {
        kaptainwutax.seedcrackerX.config.Config cfg = kaptainwutax.seedcrackerX.config.Config.get();
        if (cfg == null || !cfg.bedrockMode) return false;
        kaptainwutax.seedcrackerX.bedrock.BedrockVersion version = cfg.getBedrockVersion();
        kaptainwutax.seedcrackerX.bedrock.BedrockStructure resolved =
                kaptainwutax.seedcrackerX.bedrock.BedrockStructure.forVersion(structure, version);
        if (resolved == null || !resolved.isAvailable(version)) return false;
        return recordBedrockSample(kaptainwutax.seedcrackerX.bedrock.BedrockStructureData.at(resolved, chunkX, chunkZ), version, log);
    }

    /** Registers a fully specified Bedrock sample (including special-structure offsets). */
    public boolean addBedrockStructureSample(kaptainwutax.seedcrackerX.bedrock.BedrockStructureData data, boolean log) {
        kaptainwutax.seedcrackerX.config.Config cfg = kaptainwutax.seedcrackerX.config.Config.get();
        if (cfg == null || !cfg.bedrockMode) return false;
        kaptainwutax.seedcrackerX.bedrock.BedrockVersion version = cfg.getBedrockVersion();
        return recordBedrockSample(data, version, log);
    }

    private boolean recordBedrockSample(BedrockStructureData bd,
                                        kaptainwutax.seedcrackerX.bedrock.BedrockVersion version, boolean log) {
        if (bd == null || !bd.structure.isAvailable(version) || !addBedrockStructureData(bd)) return false;
        if (log) {
            kaptainwutax.seedcrackerX.util.Log.warn("bedrock.foundStructure", bd.structure.displayName,
                    bd.chunkX, bd.chunkZ, bd.blockX, bd.blockZ);
            int count = bedrockStructureData.size();
            kaptainwutax.seedcrackerX.util.Log.warn("bedrock.progressCount", count);
            boolean hasMtSample = false;
            for (BedrockStructureData existing : bedrockStructureData) {
                if (!existing.structure.isJavaLcg()) { hasMtSample = true; break; }
            }
            if (count >= 4 && hasMtSample && !bedrockCracker.isRunning()) {
                kaptainwutax.seedcrackerX.util.Log.warn("bedrock.autoStart", count, version.label);
                bedrockCracker.start(getBedrockStructureData(), version);
            }
        }
        return true;
    }

    public void clear() {
        this.scheduledData = ConcurrentHashMap.newKeySet();
        this.pillarData = null;
        this.baseSeedData = new ScheduledSet<>(SEED_DATA_COMPARATOR);
        this.biomeSeedData = new ScheduledSet<>(null);
        //this.hashedSeedData = null;
        this.timeMachine.shouldTerminate = true;
        this.timeMachine = new TimeMachine(this);
        this.blockUpdateQueue = new BlockUpdateQueue();
        this.bedrockStructureData.clear();
        this.bedrockCracker.stop();
    }

    public synchronized boolean addBedrockStructureData(BedrockStructureData data) {
        if (data == null) return false;
        synchronized (bedrockStructureData) {
            if (bedrockStructureData.contains(data)) return false;
            bedrockStructureData.add(data);
        }
        return true;
    }

    public List<BedrockStructureData> getBedrockStructureData() {
        synchronized (bedrockStructureData) {
            return new ArrayList<>(bedrockStructureData);
        }
    }

    public static class Entry<T> {
        public final T data;
        public final DataAddedEvent event;

        public Entry(T data, DataAddedEvent event) {
            this.data = data;
            this.event = event;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Entry<?> entry)) return false;

            if (this.data instanceof Feature.Data<?> d1 && entry.data instanceof Feature.Data<?> d2) {
                return d1.feature == d2.feature && d1.chunkX == d2.chunkX && d1.chunkZ == d2.chunkZ;
            } else if (this.data instanceof BiomeData && entry.data instanceof BiomeData) {
                return this.data.equals(entry.data);
            }

            return false;
        }

        @Override
        public int hashCode() {
            if (this.data instanceof Feature.Data<?>) {
                return ((Feature.Data<?>) this.data).chunkX * 31 + ((Feature.Data<?>) this.data).chunkZ;
            } else if (this.data instanceof BiomeData) {
                return this.data.hashCode();
            }

            return super.hashCode();
        }
    }

}
