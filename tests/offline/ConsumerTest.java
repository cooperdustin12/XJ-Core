package dev.xjcore.trail.telemetry;
import java.io.*;
import java.util.Arrays;

class ConsumerTest {
    // Synthetic wall clock aligned to the most recent generated RMC second.
    private static long wall = 1767268800000L;
    static boolean accept(Telemetry t, String line, long ms) {
        return t.accept(line, ms, wall);
    }

    public static void main(String[] args) throws IOException {
        Telemetry t = new Telemetry();
        t.connect();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        String[] expected = "waiting valid valid stale no-fix invalid valid stale valid valid".split(" ");
        long[] elapsed = {0};
        TelemetryDomain domain = new TelemetryDomain(new TelemetryDomain.Clock() {
            public long elapsedMs() { return elapsed[0]; }
            public long utcMs() { return wall; }
        });
        TelemetryDomain.Receiver[] receiver = new TelemetryDomain.Receiver[1];
        domain.connect(TelemetryDomain.Source.SIMULATION, r -> receiver[0] = r);
        String last = "";
        for (String state : expected) {
            last = in.readLine();
            long now = 100000 + Long.parseLong(last.split(",")[3]);
            if (state.equals("valid")) wall = java.time.Instant.parse(last.split(",")[6]).toEpochMilli();
            elapsed[0] = now;
            for (byte b : (last + "\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII))
                receiver[0].bytes(new byte[]{b});
            assert accept(t, last, now);
            TelemetryDomain.Snapshot view = domain.snapshot(true);
            assert view.state.equals(state);
            assert view.source == TelemetryDomain.Source.SIMULATION;
            assert view.fallback == TelemetryDomain.Fallback.PHONE;
            assert Arrays.equals(view.diagnosticPositionE7(), t.position(now));
            assert state.equals(t.state(now));
            if ("valid".equals(state)) {
                assert Arrays.equals(t.position(now), new int[]{-125000000,232500000});
            } else assert t.position(now) == null;
        }
        assert in.readLine() == null;
        assert !accept(t, last, 106601);
        String next = last.replace(",10,6600,", ",11,6700,");
        assert !accept(t, next.replace("XJ1","XJ2"), 106700);
        assert !accept(t, next.replace("gps","other"), 106700);
        assert !accept(t, next.replace("232500000","1900000000"), 106700);
        assert !accept(t, next.replace("6700","5600"), 106700);
        assert !accept(t, next.replace("2026-01","2026-99"), 106700);
        assert accept(t, next, 109499);
        assert t.position(109499) != null;
        assert t.position(109500) == null;
        assert accept(t, "XJ1,gps,12,7000,no-fix,-,-,-,-", 109501);
        assert !accept(t, next.replace(",11,6700,", ",13,7100,"), 109502);
        assert t.position(109502) == null;
        t.disconnect();
        assert !accept(t, next, 109600) && t.position(109600) == null;
        assert "disconnected".equals(t.state(109600));
        t.connect();
        assert "waiting".equals(t.state(109600));
        assert accept(t, "XJ1,gps,1,0,waiting,-,-,-,-", 109700);
        System.out.println("PASS JVM consumer: coordinates, ordering, age, malformed input, reconnect");
    }
}
