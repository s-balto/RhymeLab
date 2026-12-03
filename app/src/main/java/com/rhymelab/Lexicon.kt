package com.rhymelab
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

class Lexicon(context:Context){
 private val db:SQLiteDatabase? = if(context.assets.list("")?.contains("slavic.db")==true){
  val file=File(context.filesDir,"slavic-v3.db")
  if(!file.exists()){val tmp=File(context.filesDir,"slavic-v3.tmp");context.assets.open("slavic.db").use{input->tmp.outputStream().use{input.copyTo(it)}};check(tmp.renameTo(file))}
  SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READONLY)
 }else null
 fun available()=db!=null
 fun lookup(word:String,lang:String):List<Entry>{val out=mutableListOf<Entry>();db?.rawQuery("select marked from words where lang=? and plain=?",arrayOf(lang,RhymeEngine.key(word)))?.use{while(it.moveToNext())RhymeEngine.slavic(it.getString(0),lang)?.let(out::add)};return out}
 fun candidates(q:Entry,lang:String,type:String,syllables:Int):Sequence<Entry> = sequence {
  val d=db ?: return@sequence
  val v=when(q.sounds[q.stress]){"AA","AE","AH","AY","AW"->"A";"AO","OW","OY"->"O";"EH","EY","ER"->"E";"IH","IY"->"I";"UH","UW"->"U";else->q.sounds[q.stress]}
  val ending=q.tail.asReversed().map{it.trimEnd('\'')}.firstOrNull{it !in setOf("A","E","I","O","U","Y","AA","AE","AH","AO","AW","AY","EH","ER","EY","IH","IY","OW","OY","UH","UW") }?.let{when(it){"B"->"P";"V"->"F";"G"->"K";"D"->"T";"ZH"->"SH";"Z"->"S";else->it}} ?: ""
  val clause=if(type in setOf("exact","rich","multi","assonance")) "vowel=?" else "(vowel=? OR ending=?)"
  val args=mutableListOf(lang,v);if(clause.contains("ending"))args.add(ending)
  val extra=if(syllables>0){args.add(syllables.toString());" AND syllables=?"}else ""
  val cursor=d.rawQuery("select marked from words where lang=? AND $clause$extra",args.toTypedArray());try{while(cursor.moveToNext()){val entry=RhymeEngine.slavic(cursor.getString(0),lang);if(entry!=null)yield(entry)}}finally{cursor.close()}
 }
 fun close(){db?.close()}
}
