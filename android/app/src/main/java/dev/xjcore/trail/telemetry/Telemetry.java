package dev.xjcore.trail.telemetry;

// State is owned exclusively by TelemetryDomain's synchronized callbacks.
final class Telemetry {
    private long sequence, sent, received, age;
    private boolean connected;
    private String status;
    private int latitudeE7, longitudeE7;
    private String utc;

    void connect() {
        sequence = sent = received = age = -1;
        utc = null;
        connected = true;
        clear("waiting");
    }

    void disconnect() {
        connected = false;
        clear("disconnected");
    }

    private void clear(String next) {
        status = next;
        latitudeE7 = longitudeE7 = 0;
    }

    boolean accept(String line, long nowMs, long wallMs) {
        if (!connected || nowMs < 0 || nowMs < received || line == null || line.length() > 160)
            return false;
        String[] f = line.split(",", -1);
        if (f.length != 9 || !"XJ1".equals(f[0]) || !"gps".equals(f[1])) return false;
        try {
            long seq = Long.parseLong(f[2]), time = Long.parseLong(f[3]);
            if (seq <= sequence || time < sent || time < 0) return false;
            if ("valid".equals(f[4])) {
                long previous = Long.parseLong(f[5]);
                int lat = Integer.parseInt(f[7]), lon = Integer.parseInt(f[8]);
                if (previous < 0 || previous >= 3000 || previous > time ||
                    lat < -900000000 || lat > 900000000 || lon < -1800000000 || lon > 1800000000 ||
                    !f[6].matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z"))
                    return false;
                if (!java.time.Instant.parse(f[6]).toString().equals(f[6])) return false;
                long observed = java.time.Instant.parse(f[6]).toEpochMilli();
                if (wallMs < 0 || observed > wallMs + 1000 || observed <= wallMs - 3000) return false;
                previous = Math.max(previous, wallMs - observed);
                if (utc != null && f[6].compareTo(utc) < 0) return false;
                // A delayed repeat of the same observation cannot renew the local deadline.
                if (f[6].equals(utc)) {
                    if (!"valid".equals(status) || lat != latitudeE7 || lon != longitudeE7) return false;
                    previous = Math.min(3000, Math.max(previous, age + Math.min(3000, nowMs-received)));
                }
                age = previous;
                latitudeE7 = lat;
                longitudeE7 = lon;
                utc = f[6];
                status = "valid";
            } else {
                if (!f[4].matches("waiting|no-fix|stale|invalid")) return false;
                for (int i=5; i<9; i++) if (!"-".equals(f[i])) return false;
                clear(f[4]);
            }
            sequence = seq;
            sent = time;
            received = nowMs;
            return true;
        } catch (NumberFormatException | java.time.DateTimeException ignored) {
            return false;
        }
    }

    String state(long nowMs) {
        if (!connected) return "disconnected";
        if ("valid".equals(status) && (nowMs < received || nowMs-received >= 3000-age))
            return "stale";
        return status;
    }

    int[] position(long nowMs) {
        return "valid".equals(state(nowMs)) ? new int[]{latitudeE7, longitudeE7} : null;
    }
}
