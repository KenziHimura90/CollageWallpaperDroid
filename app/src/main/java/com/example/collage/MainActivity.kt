package com.example.collage
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
class MainActivity:AppCompatActivity(){
 override fun onCreate(s:Bundle?){super.onCreate(s)
  val root=FrameLayout(this)
  val btn=Button(this).apply{text="Установить как обои"
   setOnClickListener{
    startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
     WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,ComponentName(this@MainActivity,CollageWallpaperService::class.java)))}}
  root.addView(btn,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER))
  val gear=ImageButton(this).apply{setImageResource(R.drawable.ic_gear);setBackgroundColor(0);setPadding(24,24,24,24);contentDescription="Настройки"
   setOnClickListener{startActivity(Intent(this@MainActivity,SettingsActivity::class.java))}}
  root.addView(gear,FrameLayout.LayoutParams(150,150,Gravity.TOP or Gravity.END).apply{setMargins(0,60,20,0)})
  setContentView(root)}
}
