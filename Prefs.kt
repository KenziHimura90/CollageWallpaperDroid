package com.example.collage
import android.content.Context
object Prefs{
 private fun sp(c:Context)=c.getSharedPreferences("collage",Context.MODE_PRIVATE)
 fun get(c:Context,key:String):Set<String> = sp(c).getStringSet(key,emptySet())!!.toSet()
 fun add(c:Context,key:String,v:String){sp(c).edit().putStringSet(key,get(c,key)+v).apply()}
 fun clear(c:Context){sp(c).edit().clear().apply()}
 fun listen(c:Context,l:android.content.SharedPreferences.OnSharedPreferenceChangeListener)=sp(c).registerOnSharedPreferenceChangeListener(l)
 fun unlisten(c:Context,l:android.content.SharedPreferences.OnSharedPreferenceChangeListener)=sp(c).unregisterOnSharedPreferenceChangeListener(l)
}
