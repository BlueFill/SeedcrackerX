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
    private final AtomicLong progressChecked = new AtomicLong();
    private volatile long progressTotal;
    private volatile long startedAt;
    private volatile long phaseStartedAt;
    private volatile int structureCount;
    private volatile int mtStructureCount;
    private volatile int lcgStructureCount;
    private volatile String phase = "idle";
    private volatile String outcome = "idle";
    private volatile RunRequest pendingRun;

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

    public synchronized void restart(List<BedrockStructureData> data, BedrockVersion version) {
        RunRequest request = new RunRequest(List.copyOf(data), version, null);
        if (running.get()) {
            pendingRun = request;
            stop = true;
        } else {
            start(request.data, request.version);
        }
    }

    public Status getStatus() {
        long checked = progressChecked.get();
        long elapsed = startedAt == 0 ? 0 : Math.max(0, System.currentTimeMillis() - startedAt);
        long remaining = 0;
        if (running.get() && checked > 0 && progressTotal > checked) {
            long phaseElapsed = Math.max(0, System.currentTimeMillis() - phaseStartedAt);
            remaining = (long) ((phaseElapsed / (double) checked) * (progressTotal - checked));
        }
        return new Status(running.get(), phase, outcome, checked, progressTotal,
                structureCount, mtStructureCount, lcgStructureCount,
                candidates.size(), elapsed, remaining, startedAt != 0);
    }

    public void start(List<BedrockStructureData> data, BedrockVersion version) {
        start(data, version, null);
    }

    /**
     * @param knownLow32 when non-null, skips the MT19937 low-32 search and directly
     *                   derives bits 32-47 from any Java-LCG structure samples.
     */
    public synchronized void start(List<BedrockStructureData> data, BedrockVersion version, Integer knownLow32) {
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
        pendingRun = null;
        candidates = Collections.synchronizedList(new ArrayList<>());
        lcgCandidates = Collections.synchronizedList(new ArrayList<>());
        progressChecked.set(0);
        structureCount = mtData.size() + lcgData.size();
        mtStructureCount = mtData.size();
        lcgStructureCount = lcgData.size();
        startedAt = System.currentTimeMillis();
        phaseStartedAt = startedAt;
        outcome = "running";

        if (knownLow32 != null) {
            phase = "lcg";
            phaseStartedAt = System.currentTimeMillis();
            structureCount = lcgData.size();
            mtStructureCount = 0;
            progressTotal = 1L << 16;
            SERVICE.submit(() -> {
                try {
                    deriveLcgSeeds(Collections.singletonList(knownLow32), lcgData);
                } finally {
                    finishRun();
                }
            });
            return;
        }

        // Check the strictest samples first (special, then linear, then triangular) for fast rejection.
        mtData.sort(Comparator.comparingInt((BedrockStructureData d) -> {
            if (d.structure.isSpecial()) return 0;
            return d.structure.triangular ? 2 : 1;
        }).thenComparingInt(d -> d.structure.offsetRange()));
        phase = "low32";
        phaseStartedAt = System.currentTimeMillis();
        progressTotal = 1L << 32;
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
            AtomicLong checked = progressChecked;
            AtomicLong nextReport = new AtomicLong(1L << 28);
            long startTime = startedAt;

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
                            if ((local & ((1L << 16) - 1)) == 0) {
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
                                finishRun();
                            } else if (candidates.isEmpty()) {
                                phase = "done";
                                outcome = "done";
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
                                    phase = "done";
                                    outcome = "done";
                                    running.set(false);
                                } else {
                                    phase = "lcg";
                                    phaseStartedAt = System.currentTimeMillis();
                                    progressChecked.set(0);
                                    progressTotal = (long) candidates.size() << 16;
                                    SERVICE.submit(() -> {
                                        try {
                                            deriveLcgSeeds(new ArrayList<>(candidates), lcgData);
                                        } finally {
                                            finishRun();
                                        }
                                    });
                                }
                            }
                        }
                    }
                });
            }
        } catch (Exception e) {
            phase = "error";
            outcome = "error";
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
        long checked = 0;
        for (int lowIndex = 0; lowIndex < low32Candidates.size(); lowIndex++) {
            int low32 = low32Candidates.get(lowIndex);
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
                if ((h16 & 255) == 255) {
                    progressChecked.addAndGet(256);
                    checked += 256;
                }
            }
        }
        long totalChecked = (long) low32Candidates.size() << 16;
        if (!stop && checked < totalChecked) progressChecked.set(totalChecked);
        Log.warn("bedrock.lcgDone", lcgCandidates.size());
    }

    private synchronized void finishRun() {
        RunRequest next = pendingRun;
        pendingRun = null;
        if (next != null) {
            running.set(false);
            start(next.data, next.version, next.knownLow32);
            return;
        }
        running.set(false);
        if (stop) {
            phase = "stopped";
            outcome = "stopped";
        } else {
            phase = "done";
            outcome = "done";
        }
    }

    private record RunRequest(List<BedrockStructureData> data, BedrockVersion version, Integer knownLow32) {
    }

    public record Status(boolean running, String phase, String outcome, long checked, long total,
                         int structureCount, int mtStructureCount, int lcgStructureCount,
                         int candidateCount, long elapsedMillis, long remainingMillis, boolean started) {
        public double progressPercent() {
            return total <= 0 ? 0 : Math.min(100.0, checked * 100.0 / total);
        }
    }
}
