package dev.xjcore.trail.telemetry;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

public class TelemetryDomainTest {
    static final long BASE = 1767268800000L;
    static final String FRAME = "XJ1,gps,1,0,valid,0,2026-01-01T12:00:00Z,100,200\n";
    static class Time implements TelemetryDomain.Clock {
        long now, wall = BASE;
        public long elapsedMs() { return now; }
        public long utcMs() { return wall; }
    }
    final Time time = new Time();
    final TelemetryDomain domain = new TelemetryDomain(time);

    TelemetryDomain.Receiver open() {
        AtomicReference<TelemetryDomain.Receiver> ref = new AtomicReference<>();
        domain.connect(TelemetryDomain.Source.SIMULATION, ref::set);
        return ref.get();
    }
    static void send(TelemetryDomain.Receiver receiver, String frame) {
        receiver.bytes(frame.getBytes(StandardCharsets.US_ASCII));
    }

    @Test public void delayedFutureAndSplit() {
        TelemetryDomain.Receiver r = open();
        time.wall = BASE + 3000;
        send(r, FRAME);
        assertNull(domain.snapshot(true).diagnosticPositionE7());
        time.wall = BASE - 1001;
        send(r, FRAME);
        assertNull(domain.snapshot(true).diagnosticPositionE7());
        time.wall = BASE + 2000;
        send(r, FRAME.substring(0,12));
        assertEquals("waiting", domain.snapshot(true).state);
        send(r, FRAME.substring(12));
        assertArrayEquals(new int[]{100,200},domain.snapshot(true).diagnosticPositionE7());
        assertEquals(TelemetryDomain.Source.SIMULATION, domain.snapshot(true).source);
        assertEquals(TelemetryDomain.Fallback.PHONE, domain.snapshot(true).fallback);
        time.now = 1000;
        assertEquals("stale",domain.snapshot(false).state);
        assertEquals(TelemetryDomain.Fallback.UNAVAILABLE,domain.snapshot(false).fallback);
    }

    @Test public void boundsAndIsolation() {
        TelemetryDomain.Receiver old = open();
        send(old, FRAME.substring(0,8));
        TelemetryDomain.Receiver current = open();
        send(current, FRAME.substring(8));
        send(current, new String(new char[200]).replace('\0','X') + FRAME);
        send(current, "bad\0" + FRAME);
        assertNull(domain.snapshot(true).diagnosticPositionE7());
        old.disconnected();
        send(current, FRAME);
        assertEquals("valid", domain.snapshot(true).state);
        current.bytes(new byte[4097]);
        assertEquals("disconnected", domain.snapshot(true).state);
        send(current, FRAME);
        assertNull(domain.snapshot(true).diagnosticPositionE7());
    }

    @Test public void concurrentOldSessionCannotPublish() throws Exception {
        TelemetryDomain.Receiver old = open();
        TelemetryDomain.Receiver live = open();
        Thread late = new Thread(() -> {
            for (int i=0; i<1000; ++i) {
                send(old, FRAME.replace(",100,",",999,"));
                old.disconnected();
            }
        });
        late.start();
        send(live, FRAME);
        late.join();
        assertArrayEquals(new int[]{100,200}, domain.snapshot(true).diagnosticPositionE7());
        live.disconnected();
        assertEquals("disconnected",domain.snapshot(true).state);
    }
}
