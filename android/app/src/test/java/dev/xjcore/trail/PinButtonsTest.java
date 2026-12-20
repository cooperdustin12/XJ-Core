package dev.xjcore.trail;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.BitmapDrawable;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class PinButtonsTest {
    Home home;
    View root;
    @Before public void setup(){
        RuntimeEnvironment.getApplication().getSharedPreferences("terrainDisplay",0).edit().putBoolean("enabled",false).commit();
        home=Robolectric.buildActivity(Home.class).setup().get();
        root=home.getWindow().getDecorView();
    }
    View find(View v,String s){
        if(s.equals(v.getContentDescription()))return v;
        if(v instanceof TextView t && t.getText().toString().equals(s))return v;
        if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){
            View result=find(g.getChildAt(i),s);
            if(result!=null)return result;
        }
        return null;
    }
    void tap(View v,String s){
        View item=find(v,s);
        assertNotNull(s,item);
        while(!item.isClickable())item=(View)item.getParent();
        assertTrue(s,item.isEnabled()&&item.performClick());
    }
    void tap(String s){tap(root,s);}
    Dialog dialog(){return ShadowDialog.getLatestDialog();}
    View modal(){return dialog().getWindow().getDecorView();}
    Intent next(){return shadowOf((Activity)home).getNextStartedActivity();}
    @Test public void shareAndDrive() throws Exception {
        tap("+");tap("−");tap("Drop pin");tap("Share");
        Intent chooser=next();
        assertEquals(Intent.ACTION_CHOOSER,chooser.getAction());
        Intent send=chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertEquals(Intent.ACTION_SEND,send.getAction());
        String text=send.getStringExtra(Intent.EXTRA_TEXT);
        assertTrue(text.contains("38.650000, -80.550000"));
        tap("Copy");
        assertEquals("38.650000, -80.550000",home.getSystemService(ClipboardManager.class).getPrimaryClip().getItemAt(0).getText().toString());
        tap("Show QR");
        ImageView image=(ImageView)((ViewGroup)modal().findViewById(android.R.id.custom)).getChildAt(0);
        int[] pixels=new int[512*512];
        ((BitmapDrawable)image.getDrawable()).getBitmap().getPixels(pixels,0,512,0,0,512,512);
        String decoded=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(512,512,pixels)))).getText();
        assertTrue(decoded.endsWith("38.650000%2C-80.550000")&&text.endsWith(decoded));
        dialog().dismiss();tap("Save");tap("Unsave");tap("Name pin");
        EditText input=(EditText)((ViewGroup)modal().findViewById(android.R.id.custom)).getChildAt(0);
        input.setText("Camp");((AlertDialog)dialog()).getButton(-1).performClick();
        shadowOf(android.os.Looper.getMainLooper()).idle();
        tap("Close pin");tap("Saved");tap("1   Camp");tap("Drive");
        Intent toDrive=next();
        assertTrue(toDrive.getStringExtra("dest").contains("Camp"));
        Drive drive=Robolectric.buildActivity(Drive.class,toDrive).setup().get();
        tap(drive.getWindow().getDecorView(),"Share");
        AlertDialog options=(AlertDialog)dialog();
        options.getListView().performItemClick(null,0,0);
        Intent second=shadowOf((Activity)drive).getNextStartedActivity().getParcelableExtra(Intent.EXTRA_INTENT);
        assertTrue(second.getStringExtra(Intent.EXTRA_TEXT).endsWith(decoded));
    }
    @Test public void menus(){
        String[] labels={"Dashboard","Live telemetry","Instruments","Diagnostics","Vehicle intelligence","Export diagnostics","Explore","Saved places","Trails","Trail library","Drive","Emergency","All West Virginia","Radio guide","Internet music","Offline music"};
        String[] targets={"MainActivity",null,"Instruments","MainActivity","Vehicle",null,null,null,null,"TrailLibrary","Drive","Rescue",null,null,"Music","Campfire"};
        for(int i=0;i<labels.length;i++){
            tap("Menu");Dialog menu=dialog();tap(modal(),labels[i]);assertFalse(labels[i],menu.isShowing());
            if(targets[i]!=null)assertEquals("dev.xjcore.trail."+targets[i],next().getComponent().getClassName());
            if(dialog().isShowing())dialog().dismiss();
        }
        tap("Menu");tap(modal(),"About");tap(modal(),"Copy version details");dialog().dismiss();
        tap("Explore");tap("Nearby");dialog().dismiss();
        tap("Trails");tap("Plan route");tap("Add here");tap("Undo");tap("Exit");
        tap("Radio");
        for(String name:"GMRS Inputs FRS CB HAM Aviation NOAA MURS All WV Starred".split(" "))tap(name);
        tap("Live");tap("Dashboard · HUD");assertTrue(next().getComponent().getClassName().endsWith("MainActivity"));
    }
    <T extends Activity> T open(Class<T> cls){
        T a=Robolectric.buildActivity(cls).setup().get();
        root=a.getWindow().getDecorView();
        return a;
    }
    @Test public void instruments(){
        open(Instruments.class);
        for(String s:new String[]{"Sky","System","Hardware","Motion","Zero tilt here","Set elevation reference","Clear both references"})tap(s);
    }
    @Test public void radio(){
        open(Radio.class);
        for(String s:"GMRS Inputs FRS CB HAM Aviation NOAA MURS All WV Starred Notes Clear".split(" "))tap(s);
    }
    @Test public void audio(){
        open(Campfire.class);tap("My music");tap("Campfire");tap("Credits");dialog().dismiss();
        Music music=open(Music.class);
        for(String s:new String[]{"Stars","Recent","World","Low data","Reset","Offline music","Radio guide"})tap(s);
        assertTrue(shadowOf((Activity)music).getNextStartedActivity().getComponent().getClassName().endsWith(".Radio"));
    }
    @Test public void trails(){
        TrailLibrary trails=open(TrailLibrary.class);
        tap("+");tap("−");tap("All WV");tap("Map info");dialog().dismiss();
        tap("Import GPX");assertEquals(Intent.ACTION_OPEN_DOCUMENT,shadowOf((Activity)trails).getNextStartedActivity().getAction());
        tap("SOS");assertTrue(shadowOf((Activity)trails).getNextStartedActivity().getComponent().getClassName().endsWith(".Rescue"));
    }
    @Test public void driveEmpty(){
        open(Drive.class);
        for(String s:new String[]{"Share","Save","Plan","Guide","Steps"})assertFalse(s,find(root,s).isEnabled());
        tap("From GPS");dialog().dismiss();tap("Search");dialog().dismiss();
    }
    @Test public void locationUnavailable(){
        open(Rescue.class);
        for(String s:new String[]{"Share","Show QR","SMS draft","View fix"})assertFalse(s,find(root,s).isEnabled());
    }
    void hold(Activity a,String field) throws Exception{
        var f=a.getClass().getDeclaredField(field);f.setAccessible(true);
        View v=(View)f.get(a);
        long time=android.os.SystemClock.uptimeMillis();
        v.onTouchEvent(MotionEvent.obtain(time,time,MotionEvent.ACTION_DOWN,v.getWidth()/2f,v.getHeight()/2f,0));
        shadowOf(android.os.Looper.getMainLooper()).idleFor(750,java.util.concurrent.TimeUnit.MILLISECONDS);
        v.onTouchEvent(MotionEvent.obtain(time,time+750,MotionEvent.ACTION_UP,v.getWidth()/2f,v.getHeight()/2f,0));
    }
    @Test public void longPress() throws Exception {
        hold(home,"map");tap("Share");
        assertEquals(Intent.ACTION_CHOOSER,next().getAction());
        Drive drive=open(Drive.class);hold(drive,"board");
        ((AlertDialog)dialog()).getButton(-3).performClick();
        shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog options=(AlertDialog)dialog();
        options.getListView().performItemClick(null,0,0);
        assertEquals(Intent.ACTION_CHOOSER,shadowOf((Activity)drive).getNextStartedActivity().getAction());
    }
    @Test public void vehicle(){
        Vehicle vehicle=open(Vehicle.class);
        tap("Mount   /   Console   •   6 cylinders");
        ((AlertDialog)dialog()).getListView().performItemClick(null,1,1);
        tap("Four-stroke cylinder count");
        ((AlertDialog)dialog()).getListView().performItemClick(null,4,4);
        assertNotNull(find(root,"Mount   /   Dashboard   •   8 cylinders"));
        tap("Save engine-off baseline");
        assertFalse(vehicle.getSharedPreferences("vibration",0).contains("base1"));
    }
    @Test public void dashboardUsesMapCenter(){
        var map=child(root,FieldMap.class);
        map.getView().setCenter(new Mark(38.5,-80.5,false));
        tap("Dashboard");
        Intent intent=next();
        assertEquals(MainActivity.class.getName(),intent.getComponent().getClassName());
        assertFalse(intent.getBooleanExtra("terrainPin",true));
        assertEquals(38.5,intent.getDoubleExtra("terrainLat",0),0);
        assertEquals(-80.5,intent.getDoubleExtra("terrainLon",0),0);
    }
    @Test public void selectedPinSurvivesPan() throws Exception {
        hold(home,"map");
        var map=child(root,FieldMap.class);
        Mark pin=map.getView().getCenter();
        map.getView().setCenter(new Mark(39.0,-81.5,false));
        map.getMoved().invoke();
        tap("Dashboard");
        Intent intent=next();
        assertTrue(intent.getBooleanExtra("terrainPin",false));
        assertEquals(pin.getLat(),intent.getDoubleExtra("terrainLat",0),0);
        assertEquals(pin.getLon(),intent.getDoubleExtra("terrainLon",0),0);
    }
    @Test public void dashboard(){
        MainActivity a=open(MainActivity.class);
        tap("Diag");tap("HUD");
        for(String s:new String[]{"Trails","Drive","Radio","SOS"}){
            tap(s);
            assertNotNull(shadowOf((Activity)a).getNextStartedActivity().getComponent());
        }
    }
    void pressPositive(){
        ((AlertDialog)dialog()).getButton(-1).performClick();
        shadowOf(android.os.Looper.getMainLooper()).idle();
    }
    void addContact(){
        tap("Add trusted contact");
        ViewGroup custom=modal().findViewById(android.R.id.custom);
        ViewGroup fields=(ViewGroup)((ScrollView)custom.getChildAt(0)).getChildAt(0);
        ((EditText)fields.getChildAt(0)).setText("Test person");
        ((EditText)fields.getChildAt(1)).setText("911");
        pressPositive();assertTrue(dialog().isShowing());
        ((EditText)fields.getChildAt(1)).setText("(202) 555-0142");
        pressPositive();
    }
    Intent sent(Rescue a){return shadowOf((Activity)a).getNextStartedActivity();}
    void fix(Rescue a,float accuracy){
        android.location.Location l=new android.location.Location("gps");
        l.setLatitude(12.5);l.setLongitude(-2.25);l.setAccuracy(accuracy);
        l.setTime(System.currentTimeMillis());l.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
        a.onLocationChanged(l);
    }
    @Test public void speedDialNoFix(){
        Rescue a=open(Rescue.class);addContact();
        tap("Call");Intent dial=sent(a);
        assertEquals(Intent.ACTION_DIAL,dial.getAction());assertEquals("tel:2025550142",dial.getDataString());
        tap("Text help");assertNull(sent(a));pressPositive();
        Intent msg=sent(a);assertEquals(Intent.ACTION_SENDTO,msg.getAction());
        assertEquals("smsto:2025550142",msg.getDataString());
        assertTrue(msg.getStringExtra("sms_body").contains("No GPS"));assertFalse(msg.getStringExtra("sms_body").contains("https"));
        tap("More");((AlertDialog)dialog()).getListView().performItemClick(null,3,3);pressPositive();
        assertFalse(a.getSharedPreferences("rescue",0).contains("phone0"));
    }
    @Test public void speedDialFix(){
        Rescue a=open(Rescue.class);addContact();fix(a,5);
        tap("Text help");String msg=sent(a).getStringExtra("sms_body");
        assertTrue(msg.contains("I need help")&&msg.contains("https://www.google.com/maps/search/?api=1&query=12.500000%2C-2.250000"));
        tap("More");((AlertDialog)dialog()).getListView().performItemClick(null,1,1);
        assertTrue(sent(a).getStringExtra("sms_body").startsWith("TEST ONLY"));
        tap("More");((AlertDialog)dialog()).getListView().performItemClick(null,0,0);
        assertTrue(sent(a).getStringExtra("sms_body").contains("vehicle trouble"));
        tap("Share");Intent shared=sent(a).getParcelableExtra(Intent.EXTRA_INTENT);
        assertTrue(shared.getStringExtra(Intent.EXTRA_TEXT).contains("12.500000%2C-2.250000"));
    }
    @Test public void oldFixGuard(){
        Rescue a=open(Rescue.class);addContact();fix(a,60);
        tap("Text help");assertNull(sent(a));pressPositive();
        assertTrue(sent(a).getStringExtra("sms_body").contains("LOW ACCURACY"));
        shadowOf(android.os.Looper.getMainLooper()).idleFor(11,java.util.concurrent.TimeUnit.SECONDS);
        tap("Text help");assertNull(sent(a));pressPositive();
        assertTrue(sent(a).getStringExtra("sms_body").contains("LAST KNOWN ONLY"));
    }
    @Test public void field() throws Exception {
        FieldGuide a=open(FieldGuide.class);
        for(int i=0;i<150&&find(root,"Show all • Hunting WMAs")==null;i++){
            Thread.sleep(50);
            shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        assertNotNull(find(root,"Show all • Hunting WMAs"));
        tap("Ramps"); tap("Stocking");assertNotNull(find(root,"Latest reports online"));
        tap("Gauges");tap("Watersheds");tap("Local");dialog().dismiss();tap("Rules");dialog().dismiss();
        tap("Hunting");tap("Show all • Hunting WMAs");
        assertEquals("Hunt",a.getSharedPreferences("outdoorLayers",0).getString("field",""));
    }
    @Test public void dailyUpdates(){
        FieldGuide a=open(FieldGuide.class);
        tap("Updates");
        assertNotNull(find(root,"Refresh now"));
        android.app.job.JobScheduler jobs=a.getSystemService(android.app.job.JobScheduler.class);
        assertTrue(jobs.getPendingJob(1090).isPersisted());
        assertEquals(86400000L,jobs.getPendingJob(1090).getIntervalMillis());
        tap("Daily updates   ·   On");
        assertNull(jobs.getPendingJob(1090));
        assertNull(jobs.getPendingJob(1091));
        tap("Daily updates   ·   Off");
        assertNotNull(jobs.getPendingJob(1090));
    }
    @Test public void feedValidation(){
        FieldSync f=FieldSync.INSTANCE;
        assertEquals(2,f.stock("Date,Location\r\n1/5/2026,\"Lake A\nCreek B\"\r\n,\r\n1/5/2026,Lake A").size());
        assertThrows(IllegalArgumentException.class,()->f.stock("<html>error</html>"));
        assertThrows(IllegalArgumentException.class,()->f.news("<rss><item><title>Test</title><link>https://invalid.example/</link></item></rss>"));
        assertThrows(IllegalArgumentException.class,()->f.readings("00010","{\"features\":[]}"));
    }
    @Test public void agencySnapshots() throws Exception {
        String prefix=System.getProperty("wv.samples");
        Assume.assumeNotNull(prefix);
        FieldSync f=FieldSync.INSTANCE;
        for(String k:new String[]{"00010","00060","00065","news","stock"}){
            String raw=new String(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(prefix+k)), java.nio.charset.StandardCharsets.UTF_8);
            int count=k.equals("stock")?f.stock(raw).size():k.equals("news")?new org.json.JSONArray(f.news(raw)).length():f.readings(k,raw).size();
            System.out.println(k+" validated "+count);
            assertTrue(count>0);
        }
    }
    @Test public void statewidePicker() throws Exception {
        FieldGuide a=open(FieldGuide.class);
        tap("Lands");
        for(int i=0;i<200&&find(root,"Map statewide")==null;i++){
            Thread.sleep(50);shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        tap("Map key & sources");dialog().dismiss();
        tap("All 55 counties");
        ListView list=((AlertDialog)dialog()).getListView();
        assertEquals(56,list.getCount());
        int j=1;
        while(j<56&&!"Tucker County".equals(list.getItemAtPosition(j)))j++;
        assertTrue(j<56);list.performItemClick(null,j,j);
        assertNotNull(find(root,"Dolly Sods Wilderness"));
        assertNotNull(find(root,"Canaan Valley National Wildlife Refuge"));
        tap("Map Tucker County");
        assertEquals("Land|Tucker County",a.getSharedPreferences("outdoorLayers",0).getString("field",""));
        assertEquals(4,shadowOf(a).getResultIntent().getDoubleArrayExtra("fitLand").length);
    }
    @Test public void regionalExplorer() throws Exception {
        Regional a=open(Regional.class);
        for(int i=0;i<300&&find(root,"Routes")==null;i++){
            Thread.sleep(50);shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        tap("OH");tap("OH    Parkersburg → Marietta");
        tap("Fit");tap("Steps");((AlertDialog)dialog()).getListView().performItemClick(null,1,1);
        tap("Pin");dialog().dismiss();tap("‹ Back");
        tap("Trails");tap("VA");tap("Any class");((AlertDialog)dialog()).getListView().performItemClick(null,3,3);
        tap("Reference");tap("MD");tap("Roads");tap("WV");tap("Access");
        tap("WV    Ivy Branch");tap("Drive");
        Intent next=shadowOf(a).getNextStartedActivity();
        assertEquals(Drive.class.getName(),next.getComponent().getClassName());
        assertEquals("Ivy Branch",Place.Companion.read(next.getStringExtra("dest")).getName());
    }
    @Test public void regionalAssets() throws Exception {
        java.util.List<RegionalLine> all=RegionalLine.Companion.read(home.getAssets().open("ridge.gz"));
        for(String state:new String[]{"PA","MD","OH","VA","KY"}){
            assertEquals(6,all.stream().filter(a->a.getKind().equals("Routes")&&a.getStates().equals(state)).count());
        }
        for(RegionalLine line:all){
            assertFalse(line.getLines().isEmpty());
            if(line.getKind().equals("Routes")){
                assertTrue(line.getStart().distance(line.getEnd())>1000);
                assertTrue(line.getTurns().contains("Arrive"));
                for(String s:line.getTurns().split("\n")){
                    String[] parts=s.split("\\|",3);
                    assertEquals(3,parts.length);
                    assertTrue(Double.parseDouble(parts[0])>36);
                    assertTrue(Double.parseDouble(parts[1])< -76);
                }
            }
        }
        assertEquals(444,all.stream().filter(a->a.getKind().equals("Roads")&&a.getStates().contains("WV")).count());
    }
    @Test public void sixStateSearch() {
        TripPlan t=TripPlan.INSTANCE;
        java.util.List<Place> places=t.towns(home);
        assertEquals(5498,places.size());
        for(String name:new String[]{"Marietta, OH","Charleston, WV","Pittsburgh, PA","Oakland, MD","Winchester, VA","Ashland, KY"})
            assertEquals(name,t.search(places,name).get(0).getName());
        assertEquals(38.3,t.search(places,"38.3, -81.5").get(0).getP().getLat(),.0001);
    }
    @Test public void customRoundTrip() throws Exception {
        String file=System.getProperty("trip.fixture");
        Assume.assumeNotNull(file);
        TripPlan t=TripPlan.INSTANCE;
        String raw=new String(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(file)), java.nio.charset.StandardCharsets.UTF_8);
        java.util.List<Place> points=java.util.Arrays.asList(
            new Place("Charleston","",new Mark(38.3498,-81.6326,false)),
            new Place("Parkersburg","",new Mark(39.2668,-81.5615,false)),
            new Place("Marietta","",new Mark(39.4154,-81.4548,false)));
        org.json.JSONObject obj=t.parse(raw,points);
        assertThrows(IllegalArgumentException.class,()->t.parse(raw,points.subList(0,2)));
        assertThrows(IllegalArgumentException.class,()->t.parse("{\"code\":\"NoRoute\"}",points));
        java.io.File local=t.save(home,obj);
        assertEquals(points,t.stops(t.read(local)));
        RegionalLine trip=t.line(t.read(local));
        assertTrue(trip.getTurns().contains("Arrive"));
        assertTrue(trip.getStart().distance(points.get(0).getP())<100);
        assertTrue(trip.getEnd().distance(points.get(2).getP())<100);
        Regional a=open(Regional.class);
        for(int i=0;i<300&&find(root,"Saved trips")==null;i++){
            Thread.sleep(50);shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        tap("Plan trip");tap(modal(),"Add stop");tap(modal(),"Reverse");tap(modal(),"Remove");dialog().dismiss();
        tap("Saved trips");tap(modal(),local.getName());
        for(int i=0;i<100&&find(root,"Steps")==null;i++){
            Thread.sleep(50);shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        tap("Steps");dialog().dismiss();tap("‹ Back");tap("Saved trips");tap(modal(),"Delete");pressPositive();
        assertFalse(local.exists());
    }
    @Test public void lakeLookup(){
        for(String query:new String[]{"Summersville Lake","Where is Summersville Lake?","Summersville Lake, WV"}){
            java.util.List<Place> matches=Directory.INSTANCE.search(home,query,null);
            assertEquals("Summersville Lake",matches.get(0).getName());
            assertTrue(matches.get(0).getDetail().contains("Nicholas County, WV"));
            assertEquals("Summersville Lake State Park",matches.get(1).getName());
            assertEquals(4,matches.subList(0,6).stream().filter(p->p.getDetail().startsWith("Boat ramp")).count());
            assertTrue(matches.get(1).getDetail().contains("36 Park Rd"));
        }
    }
    @Test public void everyFieldTitle() throws Exception {
        int total=0;
        try(java.io.BufferedReader rd=new java.io.BufferedReader(new java.io.InputStreamReader(home.getAssets().open("wv/field.psv")))){
            String line;
            while((line=rd.readLine())!=null){
                String[] s=line.split("\\|");
                Mark point=new Mark(Integer.parseInt(s[3])/1e6,Integer.parseInt(s[4])/1e6,false);
                assertTrue(s[1],FieldSearch.INSTANCE.search(home,s[1]).stream().anyMatch(p->p.getName().equals(s[1])&&p.getP().distance(point)<1));
                total++;
            }
        }
        assertEquals(1384,total);
    }
    @Test public void lakeFromExplore() throws Exception {
        home=Robolectric.buildActivity(Home.class,new Intent(home,Home.class).putExtra("findWV","Where is Summersville Lake?")).setup().get();root=home.getWindow().getDecorView();
        for(int i=0;i<120&&find(root,"1   Summersville Lake")==null;i++){
            Thread.sleep(30);shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
        }
        tap("1   Summersville Lake");
        assertNull(find(root,"Drive"));
        tap("Summersville Lake: Battle Run");
        assertNotNull(find(root,"Drive"));
    }
    <T extends View> T child(View v,Class<T> cls){
        if(cls.isInstance(v))return cls.cast(v);
        if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){
            T r=child(g.getChildAt(i),cls);if(r!=null)return r;
        }
        return null;
    }
    void awaitLakeList(View v) throws Exception {
        child(v,EditText.class).setText("Where is Summersville Lake?");
        ListView list=child(v,ListView.class);
        for(int i=0;i<130&&list.getCount()<5;i++){
            Thread.sleep(25);shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
        }
        assertTrue(list.getCount()>=5);
        boolean battle=false;
        for(int i=0;i<list.getCount();i++)if(list.getItemAtPosition(i).toString().contains("Battle Run"))battle=true;
        assertTrue(battle);
    }
    @Test public void lakeFromDrive() throws Exception {
        open(Drive.class);tap("Search");awaitLakeList(modal());
    }
    @Test public void lakeFromRegional() throws Exception {
        open(Regional.class);
        for(int i=0;i<300&&find(root,"Plan trip")==null;i++){
            Thread.sleep(50);shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        tap("Plan trip");tap(modal(),"To  ·  Choose point");awaitLakeList(modal());
    }
    @Test public void lakeFromFieldGuide() throws Exception {
        open(FieldGuide.class);
        for(int i=0;i<200&&find(root,"Show all • Hunting WMAs")==null;i++){
            Thread.sleep(40);shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        tap("Fish");child(root,EditText.class).setText("Where is Summersville Lake?");
        assertNotNull(find(root,"Summersville Lake"));
        tap("Ramps");assertNotNull(find(root,"Summersville Lake: Battle Run"));
    }
    @Test public void hikingIndex() throws Exception {
        java.util.List<RegionalLine> lines=Hiking.INSTANCE.lines(home);
        assertEquals(230,lines.size());
        for(RegionalLine a:lines){
            Place p=Hiking.INSTANCE.place(a);
            assertTrue(FieldSearchKt.mapOnly(p));
            assertTrue(a.getTitle(),FieldSearch.INSTANCE.search(home,p.getName()).contains(p));
            assertTrue(a.getStart().getLat()>37&&a.getStart().getLat()<41);
            assertTrue(a.getStart().getLon()<-77&&a.getStart().getLon()>-83);
        }
    }
    @Test public void hikingMap() throws Exception {
        open(Regional.class);
        for(int i=0;i<300&&find(root,"Hiking")==null;i++){
            Thread.sleep(50);shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        tap("Hiking");
        child(root,EditText.class).setText("Where is Seneca Rocks Trail?");
        tap("WV    Seneca Rocks Trail");
        assertNotNull(find(root,"Fit"));
        assertNotNull(find(root,"GPS"));
        assertNull(find(root,"Plan"));
        assertNull(find(root,"Drive"));
    }
    @Test public void hikingFromExplore() throws Exception {
        home=Robolectric.buildActivity(Home.class,new Intent(home,Home.class).putExtra("findWV","Where is Seneca Rocks Trail?")).setup().get();root=home.getWindow().getDecorView();
        for(int i=0;i<120&&find(root,"1   Seneca Rocks Trail")==null;i++){
            Thread.sleep(30);shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
        }
        tap("1   Seneca Rocks Trail");
        assertNull(find(root,"Drive"));
        tap("View hiking map");
        Intent next=shadowOf(home).getNextStartedActivity();
        assertFalse(next.getStringExtra("hike").isEmpty());
    }
    @Test public void offRoadTab() throws Exception {
        open(FieldGuide.class);
        tap("Off-road");
        EditText query=child(root,EditText.class);
        query.setText("Hatfield McCoy Indian Ridge");
        assertNotNull(find(root,"Indian Ridge"));
        query.setText("Outlaw Trails");
        assertNotNull(find(root,"Appalachian Outlaw Trails"));
        tap("4x4");
        assertNotNull(find(root,"Ivy Branch"));
        assertNull(find(root,"Indian Ridge"));
        assertNull(find(root,"Burning Rock"));
        tap("E-bike");assertNotNull(find(root,"Tornado"));
        tap("All");
        java.util.List<RegionalLine> lines=RegionalLine.Companion.read(home.getAssets().open("ridge.gz"));
        for(RidingArea a:Offroad.INSTANCE.getAreas())if(a.getHmt())
            assertEquals(1,lines.stream().filter(l->l.getKind().equals("Access")&&l.getTitle().equals(a.getName())).count());
    }
    @Test public void healthHistory() throws Exception {
        HealthData d=HealthData.INSTANCE;
        String raw="{\"format\":\"xj-health-1\",\"utc\":\"2026-12-18T15:00:00Z\",\"demo\":false,\"seconds\":30,\"stored\":[\"P0302\"],\"pending\":null,\"samples\":{\"rpm\":[740,750,760]}}";
        org.json.JSONObject o=d.parse(raw);
        assertEquals("Unavailable",d.codes(o,"pending"));
        assertTrue(d.codes(o,"stored").contains("cylinder 2"));
        try {d.parse(raw.replace("false","true"));fail();}catch(IllegalArgumentException expected){}
        d.save(home,o);
        d.save(home,d.parse(raw.replace("15:00","16:00")));
        open(Health.class);
        assertNotNull(find(root,"Compare with earlier test"));
        tap("Review measurements");
        assertNotNull(find(modal(),"RPM"));
    }
    @Test public void offlineCatalog() throws Exception {
        Directory d=Directory.INSTANCE;
        Mark origin=new Mark(38.35,-81.63,false);
        assertEquals(26,d.getCategories().size());
        for(String category:d.getCategories()){
            java.util.List<Place> hits=d.nearby(home,category,origin,false);
            assertFalse(category,hits.isEmpty());
            for(int i=1;i<hits.size();i++)assertTrue(category,origin.distance(hits.get(i-1).getP())<=origin.distance(hits.get(i).getP()));
        }
        assertTrue(d.search(home,"pizza Charleston",origin).stream().anyMatch(p->d.info(home,p).contains("Phone")));
        assertTrue(d.search(home,"Summersville Lake",origin).get(0).getDetail().startsWith("Lake • map only"));
        assertTrue(d.search(home,"parks",origin).size()>0);
        assertFalse(d.search(home,"gas stations near me",origin).isEmpty());
        assertFalse(d.search(home,"restaurants in Charleston",origin).isEmpty());
        assertFalse(d.nearby(home,"Hospital",origin,true).isEmpty());
    }
    @Test public void blockZoomKeepsCenter(){
        var viewport=child(root,FieldMap.class).getView();
        Mark before=viewport.getCenter();
        tap("Zoom to street detail");
        assertEquals(before,viewport.getCenter());
        assertEquals(3.0,viewport.getZoom(),0);
    }
    @Test public void layerSettings(){
        tap("Layers");
        android.widget.ListView list=((AlertDialog)dialog()).getListView();
        assertEquals(12,list.getCount());assertFalse(list.isItemChecked(11));assertFalse(list.isItemChecked(10));assertTrue(list.isItemChecked(6));
        assertTrue(list.isItemChecked(3));
        assertTrue(list.isItemChecked(4));assertTrue(list.isItemChecked(5));assertFalse(list.isItemChecked(1));
    }

    @Test public void plannerBackKeepsDraftAndTab(){
        tap("Trails");tap("Plan route");tap("Add here");home.onBackPressed();
        tap("Resume plan");tap("Undo");tap("Exit");
        assertNotNull(find(root,"Plan route"));
        home.onBackPressed();assertNotNull(find(root,"Drop pin"));
    }
    @Test public void clearStaysInTrailSearch(){
        tap("Trails");
        EditText query=child(root,EditText.class);
        query.setText("zzMissingRoute");
        shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(250));
        assertNotNull(find(root,"No matching trails"));
        tap("Clear search");assertEquals("",query.getText().toString());
        assertNotNull(find(root,"Manage trails"));
    }
    @Test @Config(qualifiers="w760dp-h375dp-land")
    public void landscapeNav(){
        tap("Live");tap("Trails");tap("Plan route");tap("Exit");tap("Saved");tap("Recent");
        home.onBackPressed();assertNotNull(find(root,"Favorites"));
        tap("Explore");tap("Drop pin");tap("Close pin");tap("Menu");tap(modal(),"Close");
    }
    @Test public void gpsContinuityStates(){
        assertEquals("Acquiring GPS",TrackKt.recordingHealth(0,null));
        assertEquals("GPS healthy",TrackKt.recordingHealth(6000,5f));
        assertEquals("GPS degraded",TrackKt.recordingHealth(6001,5f));
        assertEquals("GPS degraded",TrackKt.recordingHealth(500,26f));
        assertEquals("GPS interrupted",TrackKt.recordingHealth(15001,null));
        assertEquals("GPS healthy",TrackKt.recordingHealth(200,4f));
    }
    @Test public void handlingAndRate(){
        MotionWindow w=new MotionWindow();
        for(int i=1;i<=330;i++){
            w.acceleration(i*10000000L);
            w.gyro(i*10000000L,new float[]{0,0,1});
        }
        assertTrue(w.display(3300000000L).contains("Possible handling"));
        assertTrue(w.display(3300000000L).contains("100 Hz"));
        assertTrue(w.display(8000000000L).contains("unavailable"));
    }
    void awaitLabel(View parent,String text) throws Exception{
        var loop=shadowOf(android.os.Looper.getMainLooper());
        loop.idleFor(java.time.Duration.ofMillis(260));
        for(int i=0;i<500&&find(parent,text)==null;i++){
            Thread.sleep(20);loop.idle();
        }
        assertNotNull(text,find(parent,text));
    }
    @Test public void quickTypeAndChooseLake() throws Exception{
        EditText field=child(root,EditText.class);
        field.requestFocus();
        field.setText("walm");field.setText("summ");field.setText("summersville l");
        awaitLabel(root,"Summersville Lake");
        assertNull(find(root,"Walmart"));
        tap("Summersville Lake");
        assertEquals("Summersville Lake",field.getText().toString());
        awaitLabel(root,"1   Summersville Lake");
        tap("1   Summersville Lake");
        assertNotNull(find(root,"Find access points"));
    }
    @Test public void driveCompletion() throws Exception{
        open(Drive.class);tap("Search");
        EditText edit=child(modal(),EditText.class);
        edit.setText("summersville l");
        awaitLabel(modal(),"Summersville Lake");
        tap(modal(),"Summersville Lake");
        assertEquals("Summersville Lake",edit.getText().toString());
        var list=child(modal(),ListView.class);
        var loop=shadowOf(android.os.Looper.getMainLooper());
        loop.idleFor(java.time.Duration.ofMillis(260));
        for(int i=0;i<500&&list.getCount()==0;i++){Thread.sleep(20);loop.idle();}
        assertTrue(list.getCount()>0);
        assertEquals("Summersville Lake",((Place)list.getItemAtPosition(0)).getName());
        list.performItemClick(null,0,0);
        assertTrue(dialog().isShowing());
        assertNotNull(find(modal(),"Map reference • choose an access point for driving"));
    }
    @Test public void predictionVocabulary(){
        var none=java.util.Collections.<Place>emptyList();
        for(String[] pair:new String[][]{{"charl","Charleston"},{"walma","Walmart"},{"walmat","Walmart"},{"summersvile","Summersville"},{"walmart charl","walmart Charleston"},{"phamracy","Pharmacy"},{"gas st","Fuel"}}){
            var hints=Suggestions.INSTANCE.find(home,pair[0],none,none);
            assertTrue(pair[0]+hints,hints.stream().anyMatch(h->h.getAction().equalsIgnoreCase(pair[1])));
        }
        assertTrue(Suggestions.INSTANCE.find(home,"38.6, -81.2",none,none).isEmpty());
        var cabin=new Place("Cabin","Private",new Mark(38,-81,false));
        var list=java.util.List.of(cabin);
        var suggestions=Suggestions.INSTANCE.find(home,"cab",list,list);
        assertSame(cabin,suggestions.get(0).getPlace());
        assertEquals(1,suggestions.stream().filter(h->h.getPlace()!=null).count());
    }
    @Test public void montgomeryStore(){
        Directory d=Directory.INSTANCE;
        Mark ref=new Mark(38.1764,-81.3043,false);
        for(String s:new String[]{"Dairy Queen","DQ","Dairy Q","DQ near me","Dairy Queen near me","Dairy Queen Grill & Chill","Dairy Queen in Montgomery WV","DQ Montgomery"}){
            var results=d.search(home,s,ref);
            assertFalse(s,results.isEmpty());
            var first=results.get(0);
            assertTrue(s+" "+first,first.getDetail().contains("1304 Fayette Pike")&&first.getDetail().contains("Montgomery"));
            assertTrue(s,d.info(home,first).replaceAll("[^0-9]","").contains("3044424555"));
            assertEquals(s,1,results.stream().filter(p->p.getP().distance(first.getP())<30).count());
        }
    }

    @Test public void broadPrefixIncludesLateRows(){
        Mark ref=new Mark(37.750350,-80.461090,false);
        var results=Directory.INSTANCE.search(home,"Main",ref);
        assertTrue(results.stream().anyMatch(p->p.getName().equals("Main Street United Methodist Church")&&ref.distance(p.getP())<1));
    }
    @Test public void statewideStoreOrigins() throws Exception {
        Directory d=Directory.INSTANCE;
        java.io.File fixture=new java.io.File(home.getCacheDir(),"audit.db");
        try(var input=home.getAssets().open("wv/search.db");var out=new java.io.FileOutputStream(fixture)){
            input.transferTo(out);
        }
        try(var db=android.database.sqlite.SQLiteDatabase.openDatabase(fixture.getPath(),null,android.database.sqlite.SQLiteDatabase.OPEN_READONLY);
            var c=db.rawQuery("SELECT title,y,x FROM directory WHERE kind in ('Restaurant','Fast Food','Ice Cream') AND (lower(title) LIKE 'dairy queen%' OR lower(title) LIKE 'dq %' OR lower(title)='dq')",null)){
            for(String name:new String[]{"Burger King","CVS Pharmacy","Dollar General","Exxon","GoMart","Kroger","McDonald's","Sheetz","Starbucks","Subway","Taco Bell","Tudor's Biscuit World","Walgreens","Walmart Supercenter","Wendy's"}){
                String term=name.replace("'","").replace(" Supercenter","");
                try(var stores=db.rawQuery("SELECT y,x FROM directory WHERE title=? ORDER BY x",new String[]{name})){
                    assertTrue(name,stores.getCount()>=5);
                    for(int i=0;i<5;i++){
                        stores.moveToPosition(i*(stores.getCount()-1)/4);
                        Mark origin=new Mark(stores.getInt(0)/1e6,stores.getInt(1)/1e6,false);
                        var hit=d.search(home,term,origin).get(0);
                        assertTrue(term+" "+hit,origin.distance(hit.getP())<30);
                    }
                }
            }
            assertEquals(138,c.getCount());
            while(c.moveToNext()){
                Mark ref=new Mark(c.getInt(1)/1e6,c.getInt(2)/1e6,false);
                for(String term:new String[]{"Dairy Queen","DQ"}){
                    var first=d.search(home,term,ref).get(0);
                    assertTrue(term+" "+c.getString(0)+" "+first,ref.distance(first.getP())<30);
                }
            }
        }
    }
    @Test public void adjacentMappedAddresses(){
        var results=Directory.INSTANCE.search(home,"1 Amandaville Court Saint Albans",null);
        var pins=results.stream().filter(p->p.getDetail().endsWith("Mapped address"))
            .map(Place::getP).distinct().collect(java.util.stream.Collectors.toList());
        assertEquals(2,pins.size());
        assertTrue(pins.get(0).distance(pins.get(1))<30);
    }
    @Test public void addressSearchToMap() throws Exception{
        child(root,EditText.class).setText("123 Capitol St Charleston");
        awaitLabel(root,"1   123 Capitol Street");
        tap("1   123 Capitol Street");
        var pin=child(root,FieldMap.class).getView().getCenter();
        assertTrue(pin.distance(new Mark(38.350057,-81.635650,false))<3);
    }
    @Test public void smithersBrand(){
        Mark ref=new Mark(38.1764,-81.3043,false);
        Directory d=Directory.INSTANCE;
        for(String s:new String[]{"Tudors","Tudor’s","Tudor's Biscuit World","Tudors Smithers","Tudors in Smithers WV","Tudors near me","173 Virginia Ave Smithers"}){
            var places=d.search(home,s,ref);
            assertFalse(s,places.isEmpty());
            var p=places.get(0);
            assertEquals(s,"Tudor's Biscuit World",p.getName());
            assertTrue(s,p.getDetail().contains("Smithers, WV 25186"));
            assertTrue(p.getDetail().contains("173 Virginia Ave"));
            assertTrue(ref.distance(p.getP())<130);
            assertTrue(d.info(home,p).contains("3044428989"));
            assertEquals(1,places.stream().filter(q->q.getName().equals(p.getName())&&ref.distance(q.getP())<2000).count());
        }
        assertTrue(d.nearby(home,"Food",ref,false).stream().anyMatch(p->p.getDetail().contains("173 Virginia Ave")));
        assertTrue(Suggestions.INSTANCE.find(home,"tudors",java.util.List.of(),java.util.List.of()).stream().anyMatch(h->h.getTitle().equals("Tudor's Biscuit World")));
    }
    @Test public void smithersFreshGpsBeforeFollow() throws Exception{
        var loc=new android.location.Location("gps");
        loc.setLatitude(38.1764);loc.setLongitude(-81.3043);loc.setAccuracy(8);
        loc.setTime(System.currentTimeMillis());loc.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
        home.onLocationChanged(loc);
        child(root,EditText.class).setText("Tudors");
        awaitLabel(root,"1   Tudor's Biscuit World");
        tap("1   Tudor's Biscuit World");
        assertTrue(child(root,FieldMap.class).getView().getCenter().distance(new Mark(38.175725,-81.303543,false))<3);
    }
    @Test public void searchAfterPanAndLateFix() throws Exception{
        var map=child(root,FieldMap.class);
        map.getView().setCenter(new Mark(38.35,-81.63,false));
        map.getMoved().invoke();
        child(root,EditText.class).setText("Tudors");
        awaitLabel(root,"Use my GPS");
        var loc=new android.location.Location("gps");
        loc.setLatitude(38.1764);loc.setLongitude(-81.3043);loc.setAccuracy(7);
        loc.setTime(System.currentTimeMillis());loc.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
        home.onLocationChanged(loc);
        awaitLabel(root,"Refresh GPS");
        awaitLabel(root,"1   Tudor's Biscuit World");
        assertTrue(map.getPins().get(0).getDetail().contains("Smithers"));
        tap("Search this area");
        awaitLabel(root,"1   Tudor's Biscuit World");
        assertFalse(map.getPins().get(0).getDetail().contains("Smithers"));
        tap("Use my GPS");
        awaitLabel(root,"1   Tudor's Biscuit World");
        assertTrue(map.getPins().get(0).getDetail().contains("Smithers"));
    }
}
