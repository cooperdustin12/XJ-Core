import java.io.*;
import java.util.Arrays;

class ConsumerTest {
    public static void main(String[] args) throws IOException {
        Telemetry t = new Telemetry();
        t.connect();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        String[] expected = "waiting valid valid stale no-fix invalid valid stale valid valid".split(" ");
        String last = "";
        for (String state : expected) {
            last = in.readLine();
            long now = 100000 + Long.parseLong(last.split(",")[3]);
            assert t.accept(last, now);
            assert state.equals(t.state(now));
            if ("valid".equals(state)) {
                assert Arrays.equals(t.position(now), new int[]{-125000000,232500000});
            } else assert t.position(now) == null;
        }
        assert in.readLine() == null;
        assert !t.accept(last, 106601);
        String next = last.replace(",10,6600,", ",11,6700,");
        assert !t.accept(next.replace("XJ1","XJ2"), 106700);
        assert !t.accept(next.replace("gps","other"), 106700);
        assert !t.accept(next.replace("232500000","1900000000"), 106700);
        assert !t.accept(next.replace("6700","5600"), 106700);
        assert !t.accept(next.replace("2026-01","2026-99"), 106700);
        assert t.accept(next, 109499);
        assert t.position(109499) != null;
        assert t.position(109500) == null;
        assert t.accept("XJ1,gps,12,7000,no-fix,-,-,-,-", 109501);
        assert !t.accept(next.replace(",11,6700,", ",13,7100,"), 109502);
        assert t.position(109502) == null;
        t.disconnect();
        assert !t.accept(next, 109600) && t.position(109600) == null;
        assert "disconnected".equals(t.state(109600));
        t.connect();
        assert "waiting".equals(t.state(109600));
        assert t.accept("XJ1,gps,1,0,waiting,-,-,-,-", 109700);
        System.out.println("PASS JVM consumer: coordinates, ordering, age, malformed input, reconnect");
    }
}
