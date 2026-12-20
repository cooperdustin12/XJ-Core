package dev.xjcore.trail;

import android.graphics.*;
import android.content.res.AssetManager;
import java.util.*;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class AtlasPlusTest {
    private final AssetManager assets=RuntimeEnvironment.getApplication().getAssets();
    @Test public void directionalMatch(){
        var tile=new AtlasPlus(383,-817,null);
        var target=new Mark(38.35,-81.63,false);
        var west=new Mark(38.35,-81.631,false);
        var east=new Mark(38.35,-81.629,false);
        int[] point={38350000,-81630000};
        tile.getLanes().add(new Shape(37,"E  ↑ | →",point));
        assertEquals("E  ↑ | →",AtlasPlusKt.approachLanes(List.of(tile),west,target));
        assertNull(AtlasPlusKt.approachLanes(List.of(tile),east,target));
        assertNull(AtlasPlusKt.approachLanes(List.of(tile),west,east));
        tile.getLanes().add(new Shape(37,"E  ← | ↑",point));
        assertNull(AtlasPlusKt.approachLanes(List.of(tile),west,target));
    }
    @Test public void orderedFields(){
        var book=AddressBook.INSTANCE;
        for(String q:List.of("Fayette Pike West Montgomery WV 25136","Fayette Pike West 25136","Fayette Pik"))
            assertTrue(q,book.matches(q,"Fayette Pike West","Montgomery","25136"));
        for(String q:List.of("Fayette Pi","West Fayette Pike","Fayette Montgomery","Fayette Pike East","Fayette Pike West 2513","Fayette Pike West #2","Fayette Pike West Unit 4"))
            assertFalse(q,book.matches(q,"Fayette Pike West","Montgomery","25136"));
        assertFalse(book.matches("Main St York","Main Street","New York",""));
        assertFalse(book.matches("Main St York","Main Street","",""));
    }
    @Test public void regionalAddresses(){
        var book=AddressBook.INSTANCE;
        assertTrue(book.find(assets,"156 Virginia Ave Smithers",null).stream().anyMatch(p->
            p.getP().distance(new Mark(38.176418,-81.304382,false))<2));
        assertTrue(book.find(assets,"1320 Fayette Pike West Montgomery 25136",null).stream().anyMatch(p->
            p.getP().distance(new Mark(38.179906,-81.337150,false))<2));
        assertTrue(book.find(assets,"1 North Front St Wheeling",null).stream().anyMatch(p->
            p.getP().distance(new Mark(40.071128,-80.731195,false))<2));
        assertTrue(book.find(assets,"1320 Fayette Pike East Montgomery",null).isEmpty());
    }
    @Test public void independentLaneCoverage(){
        var all=AtlasPlusKt.laneIndex(assets);
        assertEquals(821,all.getLanes().size());
        var a=new AtlasPlus(383,-817,null);
        var b=new AtlasPlus(383,-816,null);
        a.getLanes().add(new Shape(37,"E  ↑ | →",new int[]{38350000,-81600001}));
        b.getLanes().add(new Shape(37,"E  ↑ | →",new int[]{38350000,-81599999}));
        var start=new Mark(38.35,-81.601,false);
        var end=new Mark(38.35,-81.6,false);
        assertNull(AtlasPlusKt.approachLanes(List.of(a,b),start,end));
        assertNull(AtlasPlusKt.approachLanes(List.of(),start,end));
        assertNotNull(AtlasPlusKt.approachLanes(List.of(a),start,end));
    }
    @Test public void address() {
        var found=AddressBook.INSTANCE.find(assets,"123 Capitol St Charleston",null);
        assertTrue(found.stream().anyMatch(p->p.getP().distance(new Mark(38.350057,-81.635650,false))<2));
        assertTrue(AddressBook.INSTANCE.find(assets,"123456789 Capitol St",null).isEmpty());
    }
    @Test public void projectedGeometry() throws Exception {
        var blocks=AtlasPlusKt.hudBlocks(assets,new Mark(38.351,-81.633,false));
        var rows=new org.json.JSONArray(blocks);
        assertTrue(rows.length()>50 && rows.length()<=350);
        assertTrue(rows.getJSONArray(0).getDouble(0)>0);
        try(var out=new FileWriter("build/blocks.json")){out.write(blocks);}
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void layeredAtlas() throws Exception {
        String key="d_383_-817";
        var files=new HashSet<>(Arrays.asList(assets.list("wv/atlas")));
        var detail=AtlasPlus.Companion.read(assets,key,files,null);
        assertNull(detail.getImage());
        try(var input=assets.open("wv/atlas/"+key+".jpg")){
            detail.setImage(BitmapFactory.decodeStream(input));
        }
        assertEquals(510,detail.getImage().getWidth());
        assertFalse(detail.getTracks().isEmpty());
        assertFalse(detail.getLanes().isEmpty());
        var atlas=Atlas.Companion.read(assets.open("wv/"+key+".xjmap"));
        assertTrue(atlas.getItems().stream().filter(f->f.getKind()==7 &&
            detail.getRoofs().containsKey(new Ring(f.getXy()))).count()>100);
        var pts=StreetDetail.INSTANCE.read(assets.open("wv/streets/"+key+".xjs"));
        Bitmap b=Bitmap.createBitmap(1080,800,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        c.scale(2,2);
        for(String mode:new String[]{"city","satellite","lanes"}){
            boolean photo=mode.equals("satellite");
            Mark center=mode.equals("lanes")?new Mark(38.357268,-81.631823,false):new Mark(38.351,-81.633,false);
            c.drawColor(0xff101c24);
            AtlasPaintKt.draw(atlas,c,center,photo?.09:2.1,270,200,540,400,Collections.emptyList(),
                true,false,false,true,true,true,photo?Collections.emptyList():pts,List.of(detail),true,true,true,photo);
            try(var out=new FileOutputStream("build/"+mode+".png")){
                assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
            }
        }
    }
}
