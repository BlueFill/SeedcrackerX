package kaptainwutax.seedcrackerX.cracker.storage;

import kaptainwutax.seedcrackerX.util.Log;

public class ProgressListener {

    protected float progress;
    protected int count = 0;

    public ProgressListener() {
        this(0.0F);
    }

    public ProgressListener(float progress) {
        this.progress = progress;
    }

    public synchronized void addPercent(float percent, boolean alwaysLog) {
        // Show progress periodically in chat (throttled to avoid spam).
        if (alwaysLog && (this.count & 3) == 0) {
            Log.warnRaw(Log.translate("tmachine.progress") + ": " + String.format("%.1f", this.progress) + "%");
        }

        this.count++;
        this.progress += percent;
    }

}
