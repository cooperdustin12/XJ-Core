package dev.xjcore.trail.telemetry;

import java.util.Objects;

/** A transport owns its connection. Supply a new receiver for each connection. */
public final class TelemetryDomain {
    public interface Clock {
        long elapsedMs();
        long utcMs();
    }
    public interface Receiver {
        void bytes(byte[] chunk);
        void disconnected();
    }
    public interface Transport {
        void subscribe(Receiver receiver);
    }
    public enum Source { EXTERNAL_GPS, SIMULATION }
    public enum Fallback { PHONE, UNAVAILABLE }
    public static final class Snapshot {
        public final Source source;
        public final String state;
        public final Fallback fallback;
        private final int[] fix;

        private Snapshot(Source source, String state, int[] fix, boolean phoneAvailable) {
            this.source = source;
            this.state = state;
            this.fix = fix;
            fallback = phoneAvailable ? Fallback.PHONE : Fallback.UNAVAILABLE;
        }

        /** For diagnostics only. No transport feeds the navigation provider. */
        public int[] diagnosticPositionE7() { return fix == null ? null : fix.clone(); }
    }

    private final Clock clock;
    private final Telemetry data = new Telemetry();
    private Session active;
    private Source source;

    public TelemetryDomain(Clock clock) { this.clock = Objects.requireNonNull(clock); }

    public void connect(Source origin, Transport transport) {
        Objects.requireNonNull(transport);
        Session session = new Session();
        synchronized (this) {
            source = Objects.requireNonNull(origin);
            data.connect();
            active = session;
        }
        // Never call external transport code under the state lock.
        try { transport.subscribe(session); }
        catch (RuntimeException failure) { session.disconnected(); throw failure; }
    }

    public synchronized void disconnect() {
        active = null;
        data.disconnect();
    }

    public synchronized Snapshot snapshot(boolean phoneAvailable) {
        long now = clock.elapsedMs();
        return new Snapshot(source, data.state(now), data.position(now), phoneAvailable);
    }

    private final class Session implements Receiver {
        private final StringBuilder line = new StringBuilder(160);
        private boolean discard;

        @Override public void bytes(byte[] chunk) {
            synchronized (TelemetryDomain.this) {
                if (active != this || chunk == null) return;
                if (chunk.length > 4096) { disconnect(); return; }
                for (byte b : chunk) {
                    if (b == 10) {
                        if (!discard) data.accept(line.toString(), clock.elapsedMs(), clock.utcMs());
                        discard = false;
                        line.setLength(0);
                    } else if (b < 32 || b > 126 || line.length() >= 160) {
                        discard = true;
                    } else if (!discard) line.append((char)b);
                }
            }
        }

        @Override public void disconnected() {
            synchronized (TelemetryDomain.this) {
                if (active == this) disconnect();
            }
        }
    }
}
