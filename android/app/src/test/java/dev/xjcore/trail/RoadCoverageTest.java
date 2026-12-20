package dev.xjcore.trail;

import android.graphics.*;
import android.content.res.AssetManager;
import java.io.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class RoadCoverageTest {
    private final AssetManager assets=RuntimeEnvironment.getApplication().getAssets();
    private Bitmap render(Atlas atlas,Mark center,double zoom,boolean review) {
        Bitmap b=Bitmap.createBitmap(1080,800,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        c.scale(2,2);
        c.drawColor(0xff101c24);
        AtlasPaintKt.draw(atlas,c,center,zoom,270,200,540,400,Collections.emptyList(),
            true,false,false,true,true,true,Collections.emptyList(),Collections.emptyList(),
            false,false,false,false,review);
        return b;
    }
    private void save(Bitmap b,String name) throws IOException {
        try(var out=new FileOutputStream("build/"+name+".png")){
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
        }
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void midZoomLocalRoads() throws Exception {
        var center=new Mark(38.1764,-81.3043,false);
        double zoom=.018;
        var lines=new ArrayList<Shape>();
        var local=new ArrayList<Shape>();
        for(String key:AtlasKt.cells(center,540/zoom,400/zoom)){
            assertTrue(key.startsWith("m_"));
            lines.addAll(Atlas.Companion.read(assets.open("wv/"+key+".xjmap")).getItems());
            local.addAll(Atlas.Companion.read(assets.open("wv/roads/"+key+".gz")).getItems());
        }
        assertTrue(local.stream().allMatch(f->f.getKind()==3 && !f.getLabel().isBlank()));
        var before=render(new Atlas(center,center,lines),center,zoom,false);
        lines.addAll(0,local);
        var after=render(new Atlas(center,center,lines),center,zoom,false);
        int changed=0;
        for(int j=0;j<800;j+=2)for(int i=0;i<1080;i+=2)
            if(before.getPixel(i,j)!=after.getPixel(i,j))changed++;
        assertTrue(changed>1000);
        save(before,"roads-before");
        save(after,"roads-after");
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void reviewHiddenUntilSelected() throws Exception {
        var center=new Mark(38.18,-81.31,false);
        var candidate=new Shape(15,"Survey Rd",new int[]{38180000,-81312000,38180000,-81308000});
        var atlas=new Atlas(center,center,List.of(candidate));
        var blank=render(new Atlas(center,center,List.of()),center,.5,false);
        assertTrue(blank.sameAs(render(atlas,center,.5,false)));
        assertFalse(blank.sameAs(render(atlas,center,.5,true)));
    }
}
