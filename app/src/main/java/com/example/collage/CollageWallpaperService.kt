package com.example.collage
import android.content.SharedPreferences
import android.graphics.*
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.sin
class CollageWallpaperService:WallpaperService(){
 override fun onCreateEngine():Engine=CollageEngine()
 inner class Tile(val r:RectF){var cur:Bitmap?=null;var next:Bitmap?=null;var fade=0f;var loading=false;var at=0L;val ph=(Math.random()*6.28).toFloat()}
 inner class CollageEngine:Engine(){
  private val ui=Handler(Looper.getMainLooper())
  private val io=Executors.newSingleThreadExecutor()
  private val dec=Executors.newFixedThreadPool(2)
  private var tiles=listOf<Tile>();private var uris=listOf<Uri>();private var idx=0
  private var w=0;private var h=0;private var visible=false;private var lastLayout=0L
  @Volatile private var gen=0
  private val ext=listOf(".jpg",".jpeg",".png",".webp",".bmp",".heic")
  private val paint=Paint(Paint.FILTER_BITMAP_FLAG)
  private val l=SharedPreferences.OnSharedPreferenceChangeListener{_,_->loadList()}
  private val tick=object:Runnable{override fun run(){draw();if(visible)ui.postDelayed(this,33)}}
  override fun onCreate(sh:SurfaceHolder){super.onCreate(sh);Prefs.listen(applicationContext,l);loadList()}
  override fun onDestroy(){gen++;Prefs.unlisten(applicationContext,l);ui.removeCallbacks(tick);io.shutdownNow();dec.shutdownNow();super.onDestroy()}
  override fun onVisibilityChanged(v:Boolean){visible=v;ui.removeCallbacks(tick);if(v)ui.post(tick)}
  override fun onSurfaceChanged(sh:SurfaceHolder,f:Int,nw:Int,nh:Int){super.onSurfaceChanged(sh,f,nw,nh);w=nw;h=nh;layout()}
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
  private fun layout(){if(w==0)return;lastLayout=System.currentTimeMillis()
   val portrait=w<h;val C=if(portrait)4 else 6;val R=if(portrait)7 else 6
   val g=Array(R){BooleanArray(C)};val sz=listOf(1 to 1,1 to 1,2 to 1,1 to 2,2 to 2,2 to 2,3 to 2,2 to 3)
   val cw=w.toFloat()/C;val ch=h.toFloat()/R;val gap=6f*resources.displayMetrics.density;val res=ArrayList<Tile>()
   val old=tiles.mapNotNull{it.cur}.shuffled();var k=0
   for(y in 0 until R)for(x in 0 until C){if(g[y][x])continue
    val fits=sz.filter{(a,b)->x+a<=C&&y+b<=R&&(0 until b).all{j->(0 until a).all{i->!g[y+j][x+i]}}}
    val(a,b)=fits.random();for(j in 0 until b)for(i in 0 until a)g[y+j][x+i]=true
    res.add(Tile(RectF(x*cw+gap/2,y*ch+gap/2,(x+a)*cw-gap/2,(y+b)*ch-gap/2)).also{it.at=System.currentTimeMillis()+(Math.random()*4000).toLong();if(old.isNotEmpty())it.cur=old[k++%old.size]})}
   tiles=res}
  private fun request(t:Tile){if(uris.isEmpty()){t.at=System.currentTimeMillis()+2000;return}
   t.loading=true;val u=uris[idx++%uris.size];val tw=t.r.width().toInt();val th=t.r.height().toInt()
   dec.execute{val bm=decode(u,tw,th);ui.post{t.loading=false;if(bm!=null){t.next=bm;t.fade=0f}else t.at=System.currentTimeMillis()+500}}}
  private fun decode(u:Uri,tw:Int,th:Int):Bitmap?=try{
   val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
   contentResolver.openInputStream(u)?.use{BitmapFactory.decodeStream(it,null,o)}
   var s=1;while(o.outWidth/(s*2)>=tw*1.2&&o.outHeight/(s*2)>=th*1.2)s*=2
   contentResolver.openInputStream(u)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=s;inPreferredConfig=Bitmap.Config.RGB_565})}
  }catch(e:Throwable){null}
  private fun draw(){val sh=surfaceHolder;val now=System.currentTimeMillis()
   if(now-lastLayout>60000)layout()
   val c=try{sh.lockCanvas()}catch(e:Exception){null}?:return
   try{c.drawColor(Color.BLACK)
    for(t in tiles){
     if(t.next==null&&!t.loading&&now>=t.at)request(t)
     if(t.next!=null){t.fade+=0.03f;if(t.fade>=1f){t.cur=t.next;t.next=null;t.fade=0f;t.at=now+2500+(Math.random()*5000).toLong()}}
     c.save();c.clipRect(t.r)
     t.cur?.let{drawBm(c,it,t,255,now)}
     t.next?.let{drawBm(c,it,t,(t.fade*255).toInt(),now)}
     c.restore()}
   }finally{sh.unlockCanvasAndPost(c)}}
  private fun drawBm(c:Canvas,b:Bitmap,t:Tile,a:Int,now:Long){
   val z=1.1f+0.1f*sin(now/3000.0+t.ph).toFloat()
   val sc=max(t.r.width()/b.width,t.r.height()/b.height)*z
   val m=Matrix();m.postScale(sc,sc);m.postTranslate(t.r.centerX()-b.width*sc/2,t.r.centerY()-b.height*sc/2)
   paint.alpha=a;c.drawBitmap(b,m,paint)}
 }
}
