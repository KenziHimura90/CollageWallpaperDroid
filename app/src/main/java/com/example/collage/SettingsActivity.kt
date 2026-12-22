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
  info=TextView(this).also{col.addView(it)}
  b("Выбрать папку целиком"){pickFolder.launch(null)}
  b("Выбрать файлы"){pickFiles.launch(arrayOf("image/*"))}
  b("Очистить список"){Prefs.clear(this);refresh()}
  setContentView(col);refresh()}
 private fun refresh(){info.text="Папок: ${Prefs.get(this,"folders").size}, файлов: ${Prefs.get(this,"files").size}\nФайлы не копируются, читаются прямо с телефона."}
}
