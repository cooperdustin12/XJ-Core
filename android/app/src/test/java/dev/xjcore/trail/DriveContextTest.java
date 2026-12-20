package dev.xjcore.trail;

import android.location.Location;
import android.os.SystemClock;
import android.widget.TextView;
import java.util.*;
import java.lang.reflect.Field;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class DriveContextTest {
    private Location fix(long ms,float accuracy){
        Location l=new Location("gps");
        l.setLatitude(38.18);l.setLongitude(-81.31);
        l.setElapsedRealtimeNanos(ms*1000000L);
        l.setTime(System.currentTimeMillis());
        l.setAccuracy(accuracy);
        return l;
    }
    @Test public void fixBounds(){
        assertNotNull(RoadContextKt.driveFix(fix(4000,25),10000));
        assertNull(RoadContextKt.driveFix(fix(3999,25),10000));
        assertNull(RoadContextKt.driveFix(fix(10001,10),10000));
        assertNull(RoadContextKt.driveFix(fix(10000,26),10000));
        Location invalid=fix(10000,8);
        invalid.setLatitude(Double.NaN);
        assertNull(RoadContextKt.driveFix(invalid,10000));
    }
    @Test public void nearbySegmentContext(){
        Mark p=new Mark(38.18,-81.31,false);
        Shape road=new Shape(3,"Oak Street",new int[]{38180000,-81313000,38180000,-81307000});
        Shape parallel=new Shape(4,"Pine Street",new int[]{38180085,-81313000,38180085,-81307000});
        Shape restricted=new Shape(3,"Restricted private",road.getXy());
        Shape review=new Shape(15,"Survey",road.getXy());
        Shape trail=new Shape(2,"Footpath",road.getXy());
        assertEquals(List.of("Oak Street","Pine Street"),RoadContextKt.nearbyRoads(
            List.of(road,parallel,restricted,review,trail,road),p,35));
        assertTrue(RoadContextKt.nearbyRoads(List.of(road),new Mark(38.18,-81.306,false),35).isEmpty());
    }
    @Test @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    public void streetCaption() throws Exception {
        var assets=RuntimeEnvironment.getApplication().getAssets();
        var map=Atlas.Companion.read(assets.open("wv/d_383_-817.xjmap"));
        Mark center=new Mark(38.351,-81.633,false);
        var names=RoadContextKt.nearbyRoads(map.getItems(),center,35);
        assertEquals(List.of("Capitol Street"),names);
        var b=android.graphics.Bitmap.createBitmap(960,720,android.graphics.Bitmap.Config.ARGB_8888);
        var c=new android.graphics.Canvas(b);
        c.scale(2,2);
        c.drawColor(0xff101c24);
        AtlasPaintKt.draw(map,c,center,1.5,240,180,480,360);
        RoadContextKt.drawRoadCaption(c,480,329,names);
        try(var out=new java.io.FileOutputStream("build/near-roads.png")){
            assertTrue(b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out));
        }
    }
    @Test public void turnScale(){
        assertTrue(RoadContextKt.followScale(26,900)<RoadContextKt.followScale(6,900));
        assertTrue(RoadContextKt.followScale(26,120)>RoadContextKt.followScale(26,300));
        assertEquals(.95,RoadContextKt.followScale(26,80),.001);
    }
    private Field field(String name) throws Exception{
        Field f=Drive.class.getDeclaredField(name);f.setAccessible(true);return f;
    }
    @Test public void guidanceRecovery() throws Exception{
        var controller=Robolectric.buildActivity(Drive.class).setup();
        Drive d=controller.get();
        Mark a=new Mark(38.18,-81.31,false),b=new Mark(38.18,-81.30,false);
        field("trip").set(d,new RoadTrip(List.of(a,b),List.of("Demo Street"),a,b));
        field("guiding").setBoolean(d,true);
        field("misses").setInt(d,2);
        TextView summary=(TextView)field("summary").get(d);
        SystemClock.sleep(20);
        long now=SystemClock.elapsedRealtime();
        d.onLocationChanged(fix(now-4,60));
        assertTrue(summary.getText().toString().contains("paused"));
        assertEquals(0,field("misses").getInt(d));
        d.onLocationChanged(fix(now-2,7));
        assertTrue(summary.getText().toString().contains("End of mapped route"));
        d.onLocationChanged(fix(now-3,80));
        assertEquals(7,((Location)field("fix").get(d)).getAccuracy(),.01);
        d.onProviderDisabled("gps");
        assertNull(field("fix").get(d));
        assertTrue(summary.getText().toString().contains("paused"));
        controller.pause().stop().destroy();
    }
}
