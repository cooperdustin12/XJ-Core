package dev.xjcore.trail;

import android.location.*;
import android.os.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class RecordingTest {
 @Test public void lostFixRetryAndRecovery() throws Exception {
    var c=Robolectric.buildService(TrailService.class).create();
    TrailService s=c.get();
    var location=s.getSystemService(LocationManager.class);
    shadowOf(location).setProviderEnabled("gps",true);
    var app=RuntimeEnvironment.getApplication();
    shadowOf(app).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION);
    s.onStartCommand(null,0,1);
    var session=Session.INSTANCE;
    assertTrue(session.getActive());
    var loop=shadowOf(Looper.getMainLooper());
    loop.idleFor(java.time.Duration.ofSeconds(32));
    assertEquals("GPS interrupted",session.health());
    Location loc=new Location("gps");
    loc.setLatitude(38);loc.setLongitude(-81);loc.setAccuracy(5);
    loc.setTime(System.currentTimeMillis());loc.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
    s.onLocationChanged(loc);
    loop.idleFor(java.time.Duration.ofSeconds(3));
    assertEquals("GPS healthy",session.health());
    s.onStartCommand(new android.content.Intent("STOP"),0,2);
    assertFalse(session.getActive());
    var file=MotionKt.motion(session.getSelected());
    String data=new String(java.nio.file.Files.readAllBytes(file.toPath()));
    assertEquals(1,data.split(",gps_retry,",-1).length-1);
    assertTrue(data.contains(",requested,"));
    assertTrue(data.contains(",healthy,"));
    assertTrue(data.contains(",power_state,"));
    long length=file.length();
    loop.idleFor(java.time.Duration.ofSeconds(65));
    assertEquals(length,file.length());
    c.destroy();
 }
 @Test public void reviewShowsBrokenLine() throws Exception {
    var app=RuntimeEnvironment.getApplication();
    var f=new java.io.File(app.getFilesDir(),"ride-999999.csv");
    java.nio.file.Files.write(f.toPath(),"100000,38,-81,5,0\n102000,38,-81,5,0\n132000,38.01,-81,5,1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    var helper=new PinButtonsTest();
    helper.setup();
    helper.tap("Trails");helper.tap("Review recording");
    var loop=shadowOf(Looper.getMainLooper());
    android.widget.ListView list=null;
    for(int i=0;i<150&&list==null;i++){
        Thread.sleep(20);loop.idle();
        list=helper.child(helper.modal(),android.widget.ListView.class);
    }
    assertNotNull(list);
    assertTrue(list.performItemClick(null,0,0));
    for(int i=0;i<150&&helper.find(helper.modal(),"Recording quality")==null;i++){
        Thread.sleep(20);loop.idle();
    }
    helper.tap(helper.modal(),"Map");loop.idle();
    var route=helper.child(helper.root,FieldMap.class).getRoute();
    assertEquals(3,route.getPoints().size());
    assertTrue(route.getPoints().get(2).getGap());
    assertEquals(0,route.getLength(),.01);
    helper.tap("Hide overlay");
    assertNull(helper.child(helper.root,FieldMap.class).getRoute());
 }
}
