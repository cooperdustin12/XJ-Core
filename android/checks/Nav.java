import android.app.*;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.annotation.Config;
import dev.xjcore.trail.*;
import java.util.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,manifest=Config.NONE,qualifiers="w375dp-h760dp")
public class Nav {
 @Before public void assets(){
  Assert.assertTrue(RuntimeEnvironment.getApplication().getAssets().addAssetPath(System.getProperty("app.apk"))>0);
 }
 static List<View> all(View v){
  List<View> r=new ArrayList<>();
  if(v.getVisibility()!=View.VISIBLE)return r;
  r.add(v);
  if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++)r.addAll(all(g.getChildAt(i)));
  return r;
 }
 static String name(View v){
  if(v instanceof TextView t && t.length()>0)return t.getText().toString();
  return String.valueOf(v.getContentDescription());
 }
 static void tap(View root,String s){
  for(View v:all(root))if(s.equals(name(v)) || s.contentEquals(String.valueOf(v.getContentDescription()))){
   while(!v.isClickable() && v.getParent() instanceof View p)v=p;
   Assert.assertTrue("enabled "+s,v.isEnabled()); if(v instanceof CompoundButton toggle){boolean was=toggle.isChecked(); toggle.performClick(); Assert.assertNotEquals(was,toggle.isChecked());}else Assert.assertTrue("tap "+s,v.performClick());
   System.out.println("TAP "+s);return;
  }
  Assert.fail("Missing "+s);
 }
 static void dismiss(){
  var d=ShadowDialog.getLatestDialog();
  if(d!=null && d.isShowing())d.dismiss();
 }
 @Test public void menu(){
  var t=Robolectric.buildActivity(Home.class).setup();
  var v=t.get().getWindow().getDecorView();
  for(String s:new String[]{"About","Dashboard","Instruments","Vehicle intelligence","Live telemetry","Diagnostics","Export diagnostics","Explore","Saved places","Trails","Trail library","Drive","Emergency","All West Virginia","Radio guide","Internet music","Offline music","Close"}){
   tap(v,"Menu");var dialog=ShadowDialog.getLatestDialog();tap(dialog.getWindow().getDecorView(),s);
   if(s.equals("About")){tap(ShadowDialog.getLatestDialog().getWindow().getDecorView(),"Copy version details");dismiss();dialog.dismiss();}
  }
  for(String s:new String[]{"Saved","Recent","Favorites","Trails","Manage trails","Hide overlay","Radio","Starred","Full guide  ·  Notes & sources","Music","Live","Diagnostics","Dashboard · HUD","Explore","Dashboard","SOS","Drive","Zoom in","Zoom out","Nearby","Drop pin","Save","Unsave","Results"}){
   tap(v,s);dismiss();
  }
  t.pause().stop().destroy();
 }
 static <T extends Activity> void screen(Class<T> type,String... actions){
  var c=Robolectric.buildActivity(type).setup();
  var a=c.get();View root=a.getWindow().getDecorView();
  for(String action:actions){tap(root,action);dismiss();}
  tap(root,"Map");
  Assert.assertEquals(Home.class.getName(),((org.robolectric.shadows.ShadowActivity)org.robolectric.shadow.api.Shadow.extract(a)).getNextStartedActivity().getComponent().getClassName());
  tap(root,"‹ Back");Assert.assertTrue(a.isFinishing());
  c.pause().stop().destroy();
 }
 @Test public void instruments(){screen(Instruments.class,"System","Hardware","Motion","Clear both references","Sky");}
 @Test public void trails(){screen(TrailLibrary.class,"Import GPX","Save trip","Load map","−","+","Find place","All WV","SOS","Map info","Layers");}
 @Test public void hud(){screen(MainActivity.class,"Diag","HUD","Trails","Drive","Radio","SOS");}
 @Test public void drive(){screen(Drive.class,"Search","SOS","From GPS");}
 @Test public void emergency(){screen(Rescue.class,"911 • Dialer","Backtrack active recording","Hospital","Police","Fire Station","Pharmacy","Fuel","Drinking Water","Remember last good fix on this phone","Dim this screen to save battery");}
 @Test public void radio(){screen(Radio.class,"Rules","Clear","WV","Starred","Notes","GMRS","Inputs","FRS","CB","HAM","Aviation","MURS","NOAA","All");}
 @Test public void music(){screen(Music.class,"Offline music","Radio guide","Info","World","Stars","Recent","Country","Low data","Reset","Genre");}
 @Test public void local(){screen(Campfire.class,"Credits","Repeat off","Repeat all  •","My music","+ Add files","Campfire","Next","Previous","Shuffle play","Play");}
 @Test public void deviceList(){
  var app=RuntimeEnvironment.getApplication();
  var prefs=app.getSharedPreferences("deviceAudio",0);
  prefs.edit().putString("songs","[[\"content://demo/music/1\",\"Test track\",\"Artist\",190000],[\"https://example.invalid\",\"Invalid\",\"Artist\",1000]]").commit();
  var tracks=DeviceAudio.INSTANCE.read(app);
  Assert.assertEquals(1,tracks.size());Assert.assertTrue(tracks.get(0).getLocal());
  var c=Robolectric.buildActivity(Campfire.class).setup();var a=c.get();
  View root=a.getWindow().getDecorView();
  tap(root,"My music");tap(root,"+ Add files");
  var intent=((org.robolectric.shadows.ShadowActivity)org.robolectric.shadow.api.Shadow.extract(a)).getNextStartedActivity();
  Assert.assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT,intent.getAction());
  Assert.assertTrue(intent.getBooleanExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE,false));
  Assert.assertTrue(intent.getBooleanExtra(android.content.Intent.EXTRA_LOCAL_ONLY,false));
  tap(root,"Remove Test track");dismiss();
  Assert.assertEquals(1,DeviceAudio.INSTANCE.read(app).size());
  tap(root,"Test track\nArtist   ·   3:10");
  Assert.assertTrue(Airwaves.INSTANCE.getStation().getDevice());
  Airwaves.INSTANCE.setQueue(new ArrayList<>());Airwaves.INSTANCE.setIndex(0);
  DeviceAudio.INSTANCE.remove(app,tracks.get(0));Assert.assertTrue(DeviceAudio.INSTANCE.read(app).isEmpty());
  c.pause().stop().destroy();
 }
 @Test public void searchControls(){
  var c=Robolectric.buildActivity(Drive.class).setup();
  tap(c.get().getWindow().getDecorView(),"Search");
  var v=ShadowDialog.getLatestDialog().getWindow().getDecorView();
  for(String k:new String[]{"Refresh GPS","Fuel","Hospital","Pharmacy","Recent","Clear recent","Food","Camping","Charging","Police","Shelter","Fire Station","Drinking Water","Saved"}){
   tap(v,k);if(k.equals("Clear recent"))dismiss();
  }
  tap(v,"Close");c.pause().stop().destroy();
 }
 @Test public void radioReuse(){
  var c=Robolectric.buildActivity(Radio.class).setup();
  var root=c.get().getWindow().getDecorView();tap(root,"All");
  ListView list=(ListView)all(root).stream().filter(v->v instanceof ListView).findFirst().get();
  var adapter=list.getAdapter();View row=null;
  for(int i=0;i<adapter.getCount();i++){
   row=adapter.getView(i,row,list);
   var record=(List<?>)adapter.getItem(i);
   String freq=record.get(2)+" MHz";
   Assert.assertTrue(all(row).stream().anyMatch(v->name(v).equals(freq)));
  }
  System.out.println("Radio entries bound "+adapter.getCount());
  tap(row,"☆");tap(row,"+ Private note");dismiss();
  tap(root,"Starred");Assert.assertEquals(1,adapter.getCount());
  tap(adapter.getView(0,row,list),"★");Assert.assertEquals(0,adapter.getCount());
  c.pause().stop().destroy();
 }
}
