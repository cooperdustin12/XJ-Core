package dev.xjcore.trail;

import android.content.Context;
import android.os.Looper;
import android.graphics.*;
import android.view.View;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.concurrent.TimeUnit;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="w412dp-h920dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WeatherTest {
    final Weather w=Weather.INSTANCE;
    final Context c=RuntimeEnvironment.getApplication();
    final long now=System.currentTimeMillis();

    JSONArray sample() throws Exception {
        JSONArray rows=new JSONArray();
        for(var site:w.counties(c)){
            JSONObject units=new JSONObject(),daily=new JSONObject();
            String[] keys={"temperature_2m_max","temperature_2m_min","weather_code","precipitation_probability_max","wind_speed_10m_max"};
            String[] labels={"°F","°F","wmo code","%","mp/h"};
            int[] values={42+rows.length()%15,31,3,40,12};
            for(int i=0;i<keys.length;i++){
                units.put(keys[i],labels[i]);
                JSONArray series=new JSONArray();
                for(int j=0;j<5;j++)series.put(values[i]);
                daily.put(keys[i],series);
            }
            JSONArray dates=new JSONArray();
            for(int i=0;i<5;i++)dates.put(w.today(now).plusDays(i).toString());
            rows.put(new JSONObject().put("location_id",rows.length()).put("timezone","America/New_York")
                .put("latitude",site.getP().getLat()).put("longitude",site.getP().getLon())
                .put("daily_units",units).put("daily",daily.put("time",dates)));
        }
        rows.getJSONObject(0).remove("location_id");
        return rows;
    }

    @Test public void statewide() throws Exception {
        String fixture=System.getProperty("weather.fixture","");
        JSONArray rows=fixture.isEmpty()?sample():new JSONArray(new String(Files.readAllBytes(Paths.get(fixture)),java.nio.charset.StandardCharsets.UTF_8));
        long start=LocalDate.parse(rows.getJSONObject(0).getJSONObject("daily").getJSONArray("time").getString(0))
            .atTime(12,0).atZone(ZoneId.of("America/New_York")).toInstant().toEpochMilli();
        var f=w.store(c,null,rows.toString(),start);
        assertEquals(55,f.getRows().size());
        for(String name:f.getRows().keySet()){
            assertEquals(5,f.days(name,start).size());
            assertEquals(4,f.days(name,start+86400000L).size());
            assertTrue(f.days(name,start+6*86400000L).isEmpty());
        }
        assertTrue(f.fresh(start+21599999L));
        assertFalse(f.fresh(start+21600000L));
    }

    @Test public void rejectPartialAndDuplicate() throws Exception {
        var rows=sample();
        w.store(c,null,rows.toString(),now);
        rows.getJSONObject(1).put("location_id",0);
        assertThrows(Exception.class,()->w.store(c,null,rows.toString(),now+1));
        rows.remove(1);
        assertThrows(Exception.class,()->w.store(c,null,rows.toString(),now+2));
        assertEquals(now,w.cached(c,null).getSaved());
    }

    @Test public void separatePoint() throws Exception {
        var p=w.coarse(w.counties(c).get(0).getP());
        w.store(c,p,sample().getJSONObject(0).toString(),now);
        assertNotNull(w.cached(c,p));
        assertNull(w.cached(c,new Mark(38,-81,false)));
        assertNull(w.cached(c,null));
    }

    @Test public void savedScreen() throws Exception {
        w.store(c,null,sample().toString(),now);
        try(var ctrl=Robolectric.buildActivity(WeatherScreen.class).setup()){
            for(int i=0;i<3;i++){
                w.getWorker().submit(()->{}).get(12,TimeUnit.SECONDS);
                Shadows.shadowOf(Looper.getMainLooper()).idle();
            }
            View root=ctrl.get().findViewById(android.R.id.content);
            root.measure(View.MeasureSpec.makeMeasureSpec(824,1073741824),View.MeasureSpec.makeMeasureSpec(1840,1073741824));
            root.layout(0,0,824,1840);
            assertTrue(Shadows.shadowOf(root).innerText().contains("Kanawha"));
            Bitmap b=Bitmap.createBitmap(824,1840,Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));
            try(var out=new FileOutputStream("build/weather.png")){b.compress(Bitmap.CompressFormat.PNG,100,out);}
        }
    }
}
