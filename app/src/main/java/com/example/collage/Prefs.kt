package com.example.collage
import android.content.Context
object Prefs{
 private fun sp(c:Context)=c.getSharedPreferences("collage",Context.MODE_PRIVATE)
 fun get(c:Context,key:String):Set<String> = sp(c).getStringSet(key,emptySet())!!.toSet()
 fun add(c:Context,key:String,v:String){sp(c).edit().putStringSet(key,get(c,key)+v).apply()}
 fun clear(c:Context){sp(c).edit().remove("files").remove("folders").apply()}
 fun int(c:Context,k:String,d:Int)=sp(c).getInt(k,d)
 fun setInt(c:Context,k:String,v:Int){sp(c).edit().putInt(k,v).apply()}
 fun bool(c:Context,k:String,d:Boolean)=sp(c).getBoolean(k,d)
 fun setBool(c:Context,k:String,v:Boolean){sp(c).edit().putBoolean(k,v).apply()}
 fun resetSettings(c:Context){sp(c).edit().remove("tiles").remove("gap").remove("radius").remove("sec").remove("dim").remove("motion").apply()}
 fun listen(c:Context,l:android.content.SharedPreferences.OnSharedPreferenceChangeListener)=sp(c).registerOnSharedPreferenceChangeListener(l)
 fun unlisten(c:Context,l:android.content.SharedPreferences.OnSharedPreferenceChangeListener)=sp(c).unregisterOnSharedPreferenceChangeListener(l)
}
