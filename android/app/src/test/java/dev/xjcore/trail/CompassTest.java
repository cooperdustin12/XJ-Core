package dev.xjcore.trail;

import android.app.Activity;
import android.graphics.*;
import android.hardware.*;
import android.os.SystemClock;
import java.util.*;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowSensor;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class CompassTest {
    private final CompassMath math=CompassMath.INSTANCE;
    private float[] flat(double angle){
        double a=Math.toRadians(angle);
        float c=(float)Math.cos(a),s=(float)Math.sin(a);
        return new float[]{c,s,0,-s,c,0,0,0,1};
    }
    private Heading project(HeadingFilter f,float[] r,int rotation,long ms){
        return f.project(r,rotation,ms,"test",45.0,null);
    }
    @Test public void fourRotations(){
        int[] x={1,2,129,130},y={2,129,130,1};
        for(int i=0;i<4;i++)for(int a=0;a<360;a+=15){
            float[] r=flat(a),out=new float[9];
            assertTrue(SensorManager.remapCoordinateSystem(r,x[i],y[i],out));
            double reference=Math.toDegrees(SensorManager.getOrientation(out,new float[3])[0]);
            double heading=math.vector(r,i,false).getFirst();
            assertEquals(0,math.delta(reference,heading),.001);
            assertEquals(0,math.delta(a+90*i,heading),.001);
        }
    }
    @Test public void northWrap(){
        assertEquals("000° N",math.label(359.8));
        assertEquals("270° W",math.label(-90));
        assertEquals(2,math.delta(359,1),.001);
        assertEquals(-2,math.delta(1,359),.001);
        var f=new HeadingFilter();
        project(f,flat(359),0,20);
        double a=project(f,flat(1),0,100).getDegrees();
        assertTrue(Math.abs(math.delta(0,a))<.2);
    }
    @Test public void mountAndAxisReset(){
        float[] upright={1,0,0,0,0,-1,0,1,0};
        var f=new HeadingFilter();
        project(f,flat(179),0,10);
        var h=project(f,upright,0,50);
        assertEquals("Rear camera",h.getAxis());
        assertEquals(0,h.getDegrees(),.001);
        assertEquals(90,project(f,flat(0),1,100).getDegrees(),.001);
        assertNull(project(f,new float[9],1,200).getDegrees());
    }
    @Test public void tiltAndFreshStart(){
        var f=new HeadingFilter();
        float[] tilt={1,0,0,0,.8f,-.6f,0,.6f,.8f};
        assertEquals(0,project(f,tilt,0,80).getDegrees(),.001);
        assertEquals(175,project(f,flat(175),0,1500).getDegrees(),.001);
        f.reset();
        assertEquals(80,project(f,flat(80),0,1550).getDegrees(),.001);
    }
    private void send(PhoneCompass compass,int type,int quality,float... v) throws Exception{
        var constructor=SensorEvent.class.getDeclaredConstructor(int.class);
        constructor.setAccessible(true);
        SensorEvent e=constructor.newInstance(v.length);
        e.sensor=ShadowSensor.newInstance(type);
        e.accuracy=quality;
        e.timestamp=SystemClock.elapsedRealtimeNanos();
        System.arraycopy(v,0,e.values,0,v.length);
        var field=PhoneCompass.class.getDeclaredField("registered");
        field.setAccessible(true);
        ((Set<Integer>)field.get(compass)).add(type);
        compass.onSensorChanged(e);
    }
    @Test public void gravityFallbackAndInterference() throws Exception{
        var p=new PhoneCompass(Robolectric.buildActivity(Activity.class).setup().get());
        send(p,9,3,0,0,9.81f);
        send(p,2,3,0,22,-44);
        assertEquals(0,p.read().getDegrees(),.01);
        send(p,2,3,0,95,-44);
        assertNull(p.read().getDegrees());
        send(p,2,0,0,22,-44);
        assertNull(p.read().getDegrees());
        p.stop();
        assertNull(p.read().getDegrees());
    }
    @Test public void fusedStaleAndUncertain() throws Exception{
        var p=new PhoneCompass(Robolectric.buildActivity(Activity.class).setup().get());
        send(p,11,3,0,0,0,1,.1f);
        assertEquals(0,p.read().getDegrees(),.01);
        send(p,11,3,0,0,0,1,1.2f);
        assertNull(p.read().getDegrees());
        send(p,11,3,0,0,0,1,.1f);
        SystemClock.sleep(1300);
        assertNull(p.read().getDegrees());
        p.stop();
    }
    @Test public void noHeadingOnMissingData(){
        var p=new PhoneCompass(Robolectric.buildActivity(Activity.class).setup().get());
        assertNull(p.read().getDegrees());
        assertEquals("No compass sensor",p.read().getStatus());
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void dialRender() throws Exception{
        var dial=new CompassDial(RuntimeEnvironment.getApplication());
        dial.layout(0,0,800,800);
        Bitmap b=Bitmap.createBitmap(800,800,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        c.drawColor(0xff0b141b);
        dial.update(327.0,"MAGNETIC",42.0);
        dial.draw(c);
        assertTrue(dial.getContentDescription().toString().contains("327"));
        try(var out=new FileOutputStream("build/compass.png")){
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
        }
        dial.update(null,"MAGNETIC",null);
        assertEquals("Compass unavailable",dial.getContentDescription());
    }
}
