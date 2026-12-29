package kaptainwutax.seedcrackerX.bedrock;

import kaptainwutax.seedcrackerX.config.Config;
import kaptainwutax.seedcrackerX.util.Log;
import net.minecraft.ChatFormatting;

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

    public boolean isRunning() {
        return running.get();
    }

    public List<Integer> getCandidates() {
        return candidates;
    }

    public void stop() {
        stop = true;
    }

    public void start(List<BedrockStructureData> data, BedrockVersion version) {
        if (running.get()) {
            Log.warn("bedrock.alreadyRunning");
            return;
        }
        List<BedrockStructureData> filtered = new ArrayList<>();
        for (BedrockStructureData d : data) {
            if (d != null && d.structure != null && d.structure.isAvailable(version)) filtered.add(d);
        }
        if (filtered.isEmpty()) {
            Log.error("bedrock.noData");
            return;
        }
        // Check the strictest samples first (special, then linear, then triangular) for fast rejection.
        filtered.sort(Comparator.comparingInt((BedrockStructureData d) -> {
            if (d.structure.isSpecial()) return 0;
            return d.structure.triangular ? 2 : 1;
        }).thenComparingInt(d -> d.structure.offsetRange()));
        running.set(true);
        stop = false;
        candidates = Collections.synchronizedList(new ArrayList<>());
        SERVICE.submit(() -> run(filtered, version));
    }

    private void run(List<BedrockStructureData> data, BedrockVersion version) {
        try {
            Log.warn("bedrock.start", data.size(), version.label);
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
                                if (candidates.size() >= 20) {
                                    // keep going but warn
                                }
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
                            running.set(false);
                            if (candidates.isEmpty()) {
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
                                            System.out.println("[SeedCrackerX] Bedrock candidate: " + Integer.toUnsignedLong(s) + " (signed " + s + ")");
                                        }
                                    }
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
}
