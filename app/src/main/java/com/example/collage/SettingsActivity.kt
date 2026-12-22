package com.example.collage
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
class SettingsActivity:AppCompatActivity(){
 private lateinit var info:TextView
 private val pickFolder=registerForActivityResult(ActivityResultContracts.OpenDocumentTree()){u:Uri?->
  u?.let{contentResolver.takePersistableUriPermission(it,Intent.FLAG_GRANT_READ_URI_PERMISSION);Prefs.add(this,"folders",it.toString())};refresh()}
 private val pickFiles=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){l:List<Uri>->
  l.forEach{contentResolver.takePersistableUriPermission(it,Intent.FLAG_GRANT_READ_URI_PERMISSION);Prefs.add(this,"files",it.toString())};refresh()}
 override fun onCreate(s:Bundle?){super.onCreate(s)
  val col=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(48,96,48,48)}
  fun b(t:String,a:()->Unit)=Button(this).apply{text=t;setOnClickListener{a()}}.also{col.addView(it)}
  fun seek(label:String,key:String,min:Int,max:Int,def:Int,unit:String){
   val tv=TextView(this).apply{setPadding(0,36,0,0)}
   val v=Prefs.int(this,key,def).coerceIn(min,max)
   tv.text="$label: $v$unit"
   val sb=SeekBar(this).apply{this.max=max-min;progress=v-min
    setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
     override fun onProgressChanged(sb:SeekBar?,p:Int,u:Boolean){tv.text="$label: ${p+min}$unit"}
     override fun onStartTrackingTouch(sb:SeekBar?){}
     override fun onStopTrackingTouch(sb:SeekBar?){Prefs.setInt(this@SettingsActivity,key,(sb?.progress?:0)+min)}})}
   col.addView(tv);col.addView(sb)}
  info=TextView(this).also{col.addView(it)}
  b("Выбрать папку целиком"){pickFolder.launch(null)}
  b("Выбрать файлы"){pickFiles.launch(arrayOf("image/*"))}
  b("Очистить список"){Prefs.clear(this);refresh()}
  seek("Плиток по короткой стороне","tiles",2,8,4,"")
  seek("Промежутки","gap",0,16,6," dp")
  seek("Скругление углов","radius",0,24,0," dp")
  seek("Смена картинок примерно раз в","sec",3,30,5," с")
  seek("Затемнение","dim",0,60,0," %")
  col.addView(Switch(this).apply{text="Движение картинок (зум и дрейф)";isChecked=Prefs.bool(this@SettingsActivity,"motion",true);setPadding(0,36,0,0)
   setOnCheckedChangeListener{_,c->Prefs.setBool(this@SettingsActivity,"motion",c)}})
  b("Сбросить настройки вида"){Prefs.resetSettings(this);recreate()}
  setContentView(ScrollView(this).apply{addView(col)});refresh()}
 private fun refresh(){info.text="Папок: ${Prefs.get(this,"folders").size}, файлов: ${Prefs.get(this,"files").size}\nФайлы не копируются, читаются прямо с телефона."}
}
