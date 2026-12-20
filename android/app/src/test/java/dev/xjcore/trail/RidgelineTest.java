package dev.xjcore.trail;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
import java.nio.file.*;

public class RidgelineTest {
    private Mark origin = new Mark(38, -80, false);
    private String label(double lat, double lon, Float radius) {
        return RoutesKt.directLabel(origin, new Mark(lat,lon,false),radius);
    }
    @Test public void suppressUncertainHeading() {
        assertEquals("Within GPS accuracy", label(38.0001,-80,15f));
        assertEquals("At reference point",label(38,-80,null));
    }
    @Test public void nearbyFeet() { assertEquals("360 ft N · direct",label(38.001,-80,null)); }
    @Test public void compassWest() { assertTrue(label(38,-80.01,null).contains("mi W · direct")); }
    @Test public void crossesDateLine() {
        assertTrue(RoutesKt.directLabel(new Mark(0,179.999,false),new Mark(0,-179.999,false),null).contains("mi E"));
    }
    @Test public void outsideGridNeverOpensFile() {
        for (double y : new double[]{Double.NaN, 41,40.8,36.9}) {
            assertNull(TerrainPatch.INSTANCE.read(y,-80,()->{throw new AssertionError();}));
        }
    }
    @Test public void truncatedGridRejected() {
        assertThrows(EOFException.class,()->TerrainPatch.INSTANCE.read(38,-80,()->new ByteArrayInputStream(new byte[1])));
    }
    @Test public void spruceKnobTerrain() {
        int[] grid=TerrainPatch.INSTANCE.read(38.699,-79.532,()->{
            try {return Files.newInputStream(Paths.get("src/main/assets/relief.bin"));}
            catch(IOException e){throw new UncheckedIOException(e);}
        });
        assertEquals(81*81,grid.length);
        assertEquals(1435,grid[3280]);
        assertNotEquals(grid[0],grid[grid.length-1]);
    }
}
