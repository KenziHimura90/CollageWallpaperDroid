package com.example.collage
import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.provider.DocumentsContract
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
class CollageWallpaperService:WallpaperService(){
 override fun onCreateEngine():Engine=CollageEngine()
 inner class Tile(val r:RectF,rad:Float){var cur:Bitmap?=null;var next:Bitmap?=null;var fs=0L;var loading=false;var at=0L;val ph=(Math.random()*6.28).toFloat()
  val path:Path?=if(rad>0f)Path().apply{addRoundRect(r,rad,rad,Path.Direction.CW)} else null}
 inner class CollageEngine:Engine(){
  private val FADE=1400f
  private val LAYOUT_FADE=900f
  private val ui=Handler(Looper.getMainLooper())
  private val io=Executors.newSingleThreadExecutor()
  private val dec=Executors.newFixedThreadPool(2){r->Thread{Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);r.run()}}
  private var tiles=listOf<Tile>();private var prev:List<Tile>?=null;private var layoutAt=0L
  private var uris=listOf<Uri>();private var idx=0
  private var w=0;private var h=0;private var visible=false;private var lastLayout=0L
  private var saver=false;private var saverChecked=0L
  private var nTiles=4;private var gapDp=6;private var radDp=0;private var baseSec=5;private var dimPct=0;private var motion=true
  private val still:Boolean get()=saver||!motion
  private val pm=getSystemService(Context.POWER_SERVICE) as PowerManager
  @Volatile private var gen=0
  private val ext=listOf(".jpg",".jpeg",".png",".webp",".bmp",".heic")
  private val paint=Paint(Paint.FILTER_BITMAP_FLAG)
  private val m=Matrix()
  private val l=SharedPreferences.OnSharedPreferenceChangeListener{_,k->if(k=="files"||k=="folders")loadList() else{readCfg();layout()}}
  private val tick=object:Runnable{override fun run(){val d=draw();if(visible)ui.postDelayed(this,d)}}
  private fun readCfg(){val c=applicationContext
   nTiles=Prefs.int(c,"tiles",4).coerceIn(2,8);gapDp=Prefs.int(c,"gap",6).coerceIn(0,16);radDp=Prefs.int(c,"radius",0).coerceIn(0,24)
   baseSec=Prefs.int(c,"sec",5).coerceIn(3,30);dimPct=Prefs.int(c,"dim",0).coerceIn(0,60);motion=Prefs.bool(c,"motion",true)}
  override fun onCreate(sh:SurfaceHolder){super.onCreate(sh);readCfg();Prefs.listen(applicationContext,l);loadList()}
  override fun onDestroy(){gen++;Prefs.unlisten(applicationContext,l);ui.removeCallbacks(tick);io.shutdownNow();dec.shutdownNow();super.onDestroy()}
  override fun onVisibilityChanged(v:Boolean){visible=v;ui.removeCallbacks(tick);if(v)ui.post(tick)}
  override fun onSurfaceDestroyed(sh:SurfaceHolder){visible=false;ui.removeCallbacks(tick);super.onSurfaceDestroyed(sh)}
  override fun onSurfaceChanged(sh:SurfaceHolder,f:Int,nw:Int,nh:Int){super.onSurfaceChanged(sh,f,nw,nh);w=nw;h=nh;layout()}
  private fun ease(p:Float)=p*p*(3f-2f*p)
  private fun interval():Long{val base=baseSec*1000L*(if(saver)2 else 1);return (base*(0.6+Math.random()*0.8)).toLong()}
  private fun loadList(){val my=++gen;io.execute{
   if(my!=gen)return@execute
   val out=ArrayList<Uri>();var early=false
   Prefs.get(applicationContext,"files").forEach{out.add(Uri.parse(it))}
   for(f in Prefs.get(applicationContext,"folders")){
    if(my!=gen)return@execute
    scan(Uri.parse(f),out,my){
     if(!early&&out.size>=50){early=true;val s=ArrayList(out);s.shuffle();ui.post{if(my==gen){uris=s;idx=0}}}}}
   if(my!=gen)return@execute
   out.shuffle();ui.post{if(my==gen){uris=out;idx=0}}}}
  private fun scan(tree:Uri,out:MutableList<Uri>,my:Int,progress:()->Unit){
   val stack=ArrayList<String>();stack.add(DocumentsContract.getTreeDocumentId(tree))
   while(stack.isNotEmpty()&&my==gen){
    val id=stack.removeAt(stack.size-1)
    val ch=DocumentsContract.buildChildDocumentsUriUsingTree(tree,id)
    try{contentResolver.query(ch,arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE),null,null,null)?.use{c->
     while(c.moveToNext()){
      val did=c.getString(0)?:continue;val name=c.getString(1)?.lowercase()?:"";val mime=c.getString(2)?:""
      if(mime==DocumentsContract.Document.MIME_TYPE_DIR)stack.add(did)
      else if(mime.startsWith("image/")||ext.any{name.endsWith(it)})out.add(DocumentsContract.buildDocumentUriUsingTree(tree,did))}}}catch(e:Exception){}
    progress()}}
  private fun layout(){if(w==0)return;val now=System.currentTimeMillis();lastLayout=now
   val portrait=w<h
   val C=if(portrait)nTiles else max(2,Math.round(nTiles*w.toFloat()/h*0.8f))
   val R=if(portrait)max(2,Math.round(nTiles*h.toFloat()/w*0.8f)) else nTiles
   val g=Array(R){BooleanArray(C)};val sz=listOf(1 to 1,1 to 1,2 to 1,1 to 2,2 to 2,2 to 2,3 to 2,2 to 3)
   val d=resources.displayMetrics.density
   val cw=w.toFloat()/C;val ch=h.toFloat()/R;val gap=gapDp*d;val rad=radDp*d;val res=ArrayList<Tile>()
   val old=tiles.mapNotNull{it.cur}.shuffled();var k=0
   for(y in 0 until R)for(x in 0 until C){if(g[y][x])continue
    val fits=sz.filter{(a,b)->x+a<=C&&y+b<=R&&(0 until b).all{j->(0 until a).all{i->!g[y+j][x+i]}}}
    val(a,b)=fits.random();for(j in 0 until b)for(i in 0 until a)g[y+j][x+i]=true
    res.add(Tile(RectF(x*cw+gap/2,y*ch+gap/2,(x+a)*cw-gap/2,(y+b)*ch-gap/2),rad).also{it.at=now+1500+(Math.random()*4000).toLong();if(old.isNotEmpty())it.cur=old[k++%old.size]})}
   prev=if(tiles.isNotEmpty()&&old.isNotEmpty())tiles else null;layoutAt=now
   tiles=res}
  private fun request(t:Tile){if(uris.isEmpty()){t.at=System.currentTimeMillis()+2000;return}
   t.loading=true;val u=uris[idx++%uris.size];val tw=t.r.width().toInt();val th=t.r.height().toInt()
   dec.execute{val bm=decode(u,tw,th);ui.post{t.loading=false;if(bm!=null){t.next=bm;t.fs=System.currentTimeMillis()}else t.at=System.currentTimeMillis()+500}}}
  private fun decode(u:Uri,tw:Int,th:Int):Bitmap?=try{
   val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
   contentResolver.openInputStream(u)?.use{BitmapFactory.decodeStream(it,null,o)}
   var s=1;while(o.outWidth/(s*2)>=tw*1.3&&o.outHeight/(s*2)>=th*1.3)s*=2
   contentResolver.openInputStream(u)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=s;inPreferredConfig=Bitmap.Config.RGB_565})}
  }catch(e:Throwable){null}
  private fun lock(sh:SurfaceHolder):Canvas?{
   if(Build.VERSION.SDK_INT>=26){try{return sh.lockHardwareCanvas()}catch(e:Exception){}}
   return try{sh.lockCanvas()}catch(e:Exception){null}}
  private fun draw():Long{val sh=surfaceHolder;val now=System.currentTimeMillis()
   if(now-saverChecked>5000){saver=pm.isPowerSaveMode;saverChecked=now}
   if(!saver&&prev==null&&now-lastLayout>90000)layout()
   val c=lock(sh)?:return 200L
   var animating=prev!=null
   try{c.drawColor(Color.BLACK)
    val pv=prev;var ga=255
    if(pv!=null){for(t in pv)drawTile(c,t,now,255)
     val p=((now-layoutAt)/LAYOUT_FADE).coerceIn(0f,1f);ga=(ease(p)*255).toInt();if(p>=1f)prev=null}
    for(t in tiles){
     if(t.next==null&&!t.loading&&now>=t.at)request(t)
     if(t.next!=null)animating=true
     drawTile(c,t,now,ga)}
    if(dimPct>0)c.drawColor(Color.argb(dimPct*255/100,0,0,0))
   }finally{sh.unlockCanvasAndPost(c)}
   return if(animating)33L else if(saver)700L else if(still)250L else 45L}
  private fun drawTile(c:Canvas,t:Tile,now:Long,ga:Int){
   val nx=t.next;var p=0f
   if(nx!=null){p=ease(((now-t.fs)/FADE).coerceIn(0f,1f));if(p>=1f){t.cur=nx;t.next=null;t.at=now+interval();p=0f}}
   c.save()
   val pa=t.path
   if(pa!=null)c.clipPath(pa) else c.clipRect(t.r)
   t.cur?.let{drawBm(c,it,t,ga,now)}
   t.next?.let{drawBm(c,it,t,(ga*p).toInt(),now)}
   c.restore()}
  private fun drawBm(c:Canvas,b:Bitmap,t:Tile,a:Int,now:Long){
   val z=if(still)1.15f else 1.15f+0.05f*sin(now/4000.0+t.ph).toFloat()
   val px=if(still)0f else sin(now/9000.0+t.ph*2).toFloat()*0.03f*t.r.width()
   val py=if(still)0f else cos(now/11000.0+t.ph).toFloat()*0.03f*t.r.height()
   val sc=max(t.r.width()/b.width,t.r.height()/b.height)*z
   m.reset();m.postScale(sc,sc);m.postTranslate(t.r.centerX()-b.width*sc/2+px,t.r.centerY()-b.height*sc/2+py)
   paint.alpha=a;c.drawBitmap(b,m,paint)}
 }
}
