package dev.xjcore.trail.telemetry;

import android.os.SystemClock;

public final class AndroidTelemetry {
    private AndroidTelemetry() {}
    public static TelemetryDomain create() {
        return new TelemetryDomain(new TelemetryDomain.Clock() {
            @Override public long elapsedMs() { return SystemClock.elapsedRealtime(); }
            @Override public long utcMs() { return System.currentTimeMillis(); }
        });
    }
}
