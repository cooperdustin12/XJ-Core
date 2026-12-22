package dev.xjcore.trail;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, qualifiers="w412dp-h860dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LivePanelTest {
    private View find(View view, String label) {
        if (view.getVisibility()!=View.VISIBLE) return null;
        if (label.equals(view.getContentDescription()) ||
                (view instanceof TextView t && label.contentEquals(t.getText()))) return view;
        if (view instanceof ViewGroup g) {
            for(int i=0;i<g.getChildCount();i++) {
                View match=find(g.getChildAt(i), label);
                if(match!=null) return match;
            }
        }
        return null;
    }
    private void tap(View root,String label) {
        View v=find(root,label);
        assertNotNull(label,v);
        while(!v.isClickable()) v=(View)v.getParent();
        assertTrue(v.performClick());
    }
    private void draw(View root,int w,int h,String name) throws Exception {
        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        root.layout(0,0,w,h);
        Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bitmap);
        c.drawColor(0xff111920);
        root.draw(c);
        try(var file=new FileOutputStream("build/live-"+name+".png")) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,file));
        }
    }
    private Home home() {
        RuntimeEnvironment.getApplication().getSharedPreferences("terrainDisplay",0)
            .edit().putBoolean("enabled",false).commit();
        return Robolectric.buildActivity(Home.class).setup().get();
    }
    @Test public void liveTab() throws Exception {
        Home home=home();
        View root=((ViewGroup)home.findViewById(android.R.id.content)).getChildAt(0);
        tap(root,"Live");
        assertNotNull(find(root,"Speed unavailable"));
        tap(root,"Test signal");
        assertNotNull(find(root,"Fresh fix · 0 s"));
        assertNotNull(find(root,"No fresh coordinates"));
        tap(root,"Simulate delay");
        assertNotNull(find(root,"Expired fix · 3 s"));
        tap(root,"Disconnect");
        assertNotNull(find(root,"Disconnected"));
        tap(root,"Reset");
        draw(root,824,1720,"waiting");
        LivePanel panel=(LivePanel)find(root,"PHONE GPS").getParent().getParent().getParent();
        for(int i=0;i<60;i++) {
            if(i>=20 && i<23) continue;
            int speed=(int)(26+9*Math.sin(i*.18)+6*Math.cos(i*.4)+i*.30);
            panel.sample(60000L,1000L+i*1000,i==59 ? 42 : speed);
        }
        panel.update(42,315,1860,"±5 m","38.650000, -80.550000",null);
        assertNotNull(find(root,"315° NW"));
        draw(root,824,1720,"sample");
        panel.sample(121000L,null,null);
        assertNotNull(find(root,"No samples"));
        tap(root,"Map");
        tap(root,"Hide map");
        tap(root,"Explore");
        assertNotNull(find(root,"Dashboard"));
        assertNull(find(root,"PHONE GPS"));
    }
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    public void phoneFixExpires() throws Exception {
        Home home=home();
        View root=((ViewGroup)home.findViewById(android.R.id.content)).getChildAt(0);
        tap(root,"Live");
        android.location.Location fix=new android.location.Location("gps");
        fix.setLatitude(38.65);
        fix.setLongitude(-80.55);
        fix.setAccuracy(5);
        fix.setTime(System.currentTimeMillis());
        fix.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
        fix.setSpeed(0f);
        fix.setBearing(120);
        home.onLocationChanged(fix);
        assertNotNull(find(root,"Speed 0 miles per hour"));
        assertNull(find(root,"120° SE"));
        tap(root,"Test signal");
        assertNotNull(find(root,"Speed 0 miles per hour"));
        draw(root,640,1280,"small");
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            .idleFor(java.time.Duration.ofSeconds(12));
        assertNotNull(find(root,"Speed unavailable"));
        assertNotNull(find(root,"No fresh coordinates"));
    }
    @Test @Config(qualifiers="w860dp-h412dp-land-xhdpi")
    public void wide() throws Exception {
        Home home=home();
        View root=((ViewGroup)home.findViewById(android.R.id.content)).getChildAt(0);
        tap(root,"Live");
        assertNotNull(find(root,"PHONE GPS"));
        assertNull(find(root,"Hide map"));
        draw(root,1720,824,"wide");
    }
}
