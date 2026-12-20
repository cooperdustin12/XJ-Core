package dev.xjcore.trail;

import android.graphics.*;
import java.io.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class StreetTest {
    @Test public void longRoadCrossingScreen(){
        var q=StreetDetail.INSTANCE.anchor(-300,100,700,100,400,200,42);
        assertEquals(200f,q.getFirst(),.001f);
        assertEquals(100f,q.getSecond(),.001f);
        assertNull(StreetDetail.INSTANCE.anchor(-300,300,700,300,400,200,42));
        assertNull(StreetDetail.INSTANCE.anchor(100,0,100,300,120,200,80));
    }

    @Test public void malformedStreetTile(){
        assertThrows(IOException.class,()->StreetDetail.INSTANCE.read(new ByteArrayInputStream(new byte[8])));
    }

    @Test public void terrainReplayedOnReload() throws Exception {
        var hud=new Hud(Robolectric.buildActivity(android.app.Activity.class).setup().get());
        var payload=Hud.class.getDeclaredField("terrainScript");
        payload.setAccessible(true);
        payload.set(hud,"window.terrain(null,'Map pin')");
        var client=hud.getWebViewClient();
        client.onPageStarted(hud,"https://hud.invalid/",null);
        client.onPageFinished(hud,"https://hud.invalid/");
        assertEquals(payload.get(hud),Shadows.shadowOf((android.webkit.WebView)hud).getLastEvaluatedJavascript());
        hud.destroy();
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void charlestonStreetRender() throws Exception {
        var assets=RuntimeEnvironment.getApplication().getAssets();
        var atlas=Atlas.Companion.read(assets.open("wv/d_383_-817.xjmap"));
        var points=StreetDetail.INSTANCE.read(assets.open("wv/streets/d_383_-817.xjs"));
        assertTrue(points.stream().anyMatch(a->a.getKind()==30));
        assertTrue(points.stream().anyMatch(a->a.getKind()==36));
        Bitmap bitmap=Bitmap.createBitmap(920,740,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);
        canvas.scale(2,2);
        Mark center=new Mark(38.351,-81.633,false);
        int[] before=new int[920*740],after=new int[920*740];
        for (int i=0;i<2;i++){
            canvas.drawColor(0xff101c24);
            AtlasPaintKt.draw(atlas,canvas,center,2.1,230,185,460,370,Collections.emptyList(),
                true,false,false,true,true,true,i==0?Collections.emptyList():points);
            bitmap.getPixels(i==0?before:after,0,920,0,0,920,740);
        }
        int changed=0;
        for(int i=0;i<before.length;i++) if(before[i]!=after[i]) changed++;
        assertTrue("Detail must draw on the base map",changed>500);
        try(var out=new FileOutputStream("build/street-preview.png")){
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));
        }
    }
}
