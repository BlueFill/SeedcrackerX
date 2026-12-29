package kaptainwutax.seedcrackerX.bedrock;

import kaptainwutax.seedcrackerX.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class BedrockCracker {
    private static final ExecutorService SERVICE = Executors.newFixedThreadPool(Math.max(2, Runtime.getRuntime().availableProcessors() / 2), Thread.ofPlatform().daemon().factory());
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile boolean stop = false;
    private volatile List<Integer> candidates = Collections.synchronizedList(new ArrayList<>());
    private volatile List<Long> lcgCandidates = Collections.synchronizedList(new ArrayList<>());

    public boolean isRunning() {
        return running.get();
    }

    public List<Integer> getCandidates() {
        return candidates;
    }

    public List<Long> getLcgCandidates() {
        return lcgCandidates;
    }

    public void stop() {
        stop = true;
    }

    public void start(List<BedrockStructureData> data, BedrockVersion version) {
        start(data, version, null);
    }

    /**
     * @param knownLow32 when non-null, skips the MT19937 low-32 search and directly
     *                   derives bits 32-47 from any Java-LCG structure samples.
     */
    public void start(List<BedrockStructureData> data, BedrockVersion version, Integer knownLow32) {
        if (running.get()) {
            Log.warn("bedrock.alreadyRunning");
            return;
        }
        List<BedrockStructureData> mtData = new ArrayList<>();
        List<BedrockStructureData> lcgData = new ArrayList<>();
        for (BedrockStructureData d : data) {
            if (d == null || d.structure == null || !d.structure.isAvailable(version)) continue;
            if (d.structure.isJavaLcg()) lcgData.add(d);
            else mtData.add(d);
        }
        if (mtData.isEmpty() && lcgData.isEmpty()) {
            Log.error("bedrock.noData");
            return;
        }
        if (knownLow32 == null && mtData.isEmpty()) {
            // Java LCG structures only constrain bits 32-47; the lower 32 bits must come
            // from MT19937 structures (or an externally known seed).
            Log.errorRaw(Log.translate("bedrock.needLow32"));
            return;
        }

        running.set(true);
        stop = false;
        candidates = Collections.synchronizedList(new ArrayList<>());
        lcgCandidates = Collections.synchronizedList(new ArrayList<>());

        if (knownLow32 != null) {
            SERVICE.submit(() -> {
                try {
                    deriveLcgSeeds(Collections.singletonList(knownLow32), lcgData);
                } finally {
                    running.set(false);
                }
            });
            return;
        }

        // Check the strictest samples first (special, then linear, then triangular) for fast rejection.
        mtData.sort(Comparator.comparingInt((BedrockStructureData d) -> {
            if (d.structure.isSpecial()) return 0;
            return d.structure.triangular ? 2 : 1;
        }).thenComparingInt(d -> d.structure.offsetRange()));
        SERVICE.submit(() -> run(mtData, lcgData, version));
    }

    private void run(List<BedrockStructureData> data, List<BedrockStructureData> lcgData, BedrockVersion version) {
        try {
            Log.warn("bedrock.start", data.size(), version.label);
            if (!lcgData.isEmpty()) {
                Log.warn("bedrock.lcgSamples", lcgData.size());
            }
            long total = 1L << 32;
            int threads = Math.max(2, Runtime.getRuntime().availableProcessors());
            long chunk = total / threads;
            AtomicInteger doneThreads = new AtomicInteger(0);
            AtomicLong checked = new AtomicLong(0);
            AtomicLong nextReport = new AtomicLong(1L << 28);
            long startTime = System.currentTimeMillis();

            for (int t = 0; t < threads; t++) {
                final long start = t * chunk;
                final long end = (t == threads - 1) ? total : (t + 1) * chunk;
                SERVICE.submit(() -> {
                    try {
                        long local = 0;
                        for (long s = start; s < end && !stop; s++) {
                            int seed = (int) s;
                            boolean ok = true;
                            for (BedrockStructureData d : data) {
                                if (!d.matchesSeed(seed)) { ok = false; break; }
                            }
                            if (ok) {
                                candidates.add(seed);
                                Log.printSeed("bedrock.foundSeed", Integer.toUnsignedLong(seed));
                            }
                            local++;
                            if ((local & ((1L << 20) - 1)) == 0) {
                                long c = checked.addAndGet(local);
                                local = 0;
                                long threshold = nextReport.get();
                                if (c >= threshold && nextReport.compareAndSet(threshold, threshold + (1L << 28))) {
                                    double pct = (c * 100.0) / total;
                                    long elapsed = Math.max(1, System.currentTimeMillis() - startTime);
                                    double seedsPerMs = c / (double) elapsed;
                                    long remaining = (long) ((total - c) / Math.max(1.0, seedsPerMs));
                                    Log.warn("bedrock.progress", String.format("%.2f", pct), c, total, remaining / 1000);
                                }
                            }
                        }
                        if (local > 0) checked.addAndGet(local);
                    } finally {
                        if (doneThreads.incrementAndGet() == threads) {
                            if (stop) {
                                running.set(false);
                            } else if (candidates.isEmpty()) {
                                running.set(false);
                                Log.error("bedrock.none");
                            } else {
                                Log.warn("bedrock.done", candidates.size());
                                synchronized (candidates) {
                                    int shown = 0;
                                    for (Integer s : candidates) {
                                        Log.printSeed("bedrock.foundSeed", Integer.toUnsignedLong(s));
                                        if (++shown >= 10) break;
                                    }
                                    if (candidates.size() > 10) {
                                        Log.warn("bedrock.moreInConsole", candidates.size() - 10);
                                        for (Integer s : candidates) {
                                            System.out.println("[SeedCrackerX] Bedrock low32 candidate: " + Integer.toUnsignedLong(s) + " (signed " + s + ")");
                                        }
                                    }
                                }
                                if (lcgData.isEmpty()) {
                                    running.set(false);
                                } else {
                                    SERVICE.submit(() -> {
                                        try {
                                            deriveLcgSeeds(new ArrayList<>(candidates), lcgData);
                                        } finally {
                                            running.set(false);
                                        }
                                    });
                                }
                            }
                        }
                    }
                });
            }
        } catch (Exception e) {
            running.set(false);
            e.printStackTrace();
            Log.error("bedrock.error");
        }
    }

    /**
     * Phase 2: Java LCG structures (e.g. Trial Chambers) determine bits 32-47 from
     * the low 32 bits of the world seed (repos/mcbe-seedcracker/core/high32.py).
     * Bits 48-63 still need verification with biome samples.
     */
    private void deriveLcgSeeds(List<Integer> low32Candidates, List<BedrockStructureData> lcgData) {
        if (lcgData.isEmpty()) return;
        Log.warn("bedrock.lcgStart", low32Candidates.size(), lcgData.size());
        int shown = 0;
        for (int low32 : low32Candidates) {
            if (stop) break;
            long low = Integer.toUnsignedLong(low32);
            for (int h16 = 0; h16 < 65536 && !stop; h16++) {
                long candidate48 = ((long) h16 << 32) | low;
                boolean ok = true;
                for (BedrockStructureData d : lcgData) {
                    if (!d.matchesCandidate48(candidate48)) { ok = false; break; }
                }
                if (ok) {
                    lcgCandidates.add(candidate48);
                    System.out.println("[SeedCrackerX] Bedrock lower-48 seed candidate: " + candidate48
                            + " (0x" + String.format("%012X", candidate48) + "), upper 16 bits unverified");
                    if (shown < 10) {
                        Log.printSeed("bedrock.foundLcgSeed", candidate48);
                        shown++;
                    }
                }
            }
        }
        Log.warn("bedrock.lcgDone", lcgCandidates.size());
    }
}
