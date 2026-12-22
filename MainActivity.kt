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
  val gear=ImageButton(this).apply{setImageResource(android.R.drawable.ic_menu_preferences);setBackgroundColor(0)
   setOnClickListener{startActivity(Intent(this@MainActivity,SettingsActivity::class.java))}}
  root.addView(gear,FrameLayout.LayoutParams(140,140,Gravity.TOP or Gravity.END).apply{setMargins(0,60,20,0)})
  setContentView(root)}
}
