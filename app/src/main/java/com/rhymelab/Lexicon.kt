package com.rhymelab
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

class Lexicon(context:Context){
 private val db:SQLiteDatabase? = if(context.assets.list("")?.contains("slavic.db")==true){
  val file=File(context.filesDir,"slavic-v4.db")
  if(!file.exists()){val tmp=File(context.filesDir,"slavic-v4.tmp");context.assets.open("slavic.db").use{input->tmp.outputStream().use{input.copyTo(it)}};check(tmp.renameTo(file))}
  SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READONLY).also{File(context.filesDir,"slavic-v3.db").delete()}
 }else null
 fun available()=db!=null
 fun lookup(word:String,lang:String):List<Entry>{val out=mutableListOf<Entry>();db?.rawQuery("select marked from words where lang=? and plain=?",arrayOf(lang,RhymeEngine.key(word)))?.use{while(it.moveToNext())RhymeEngine.slavic(it.getString(0),lang)?.let(out::add)};return out}
 fun candidates(q:Entry,lang:String,type:String,syllables:Int):Sequence<Entry> = sequence {
  val d=db ?: return@sequence
  val v=when(q.sounds[q.stress]){"AA","AE","AH","AY","AW"->"A";"AO","OW","OY"->"O";"EH","EY","ER"->"E";"IH","IY"->"I";"UH","UW"->"U";else->q.sounds[q.stress]}
  val ending=q.tail.asReversed().map{it.trimEnd('\'')}.firstOrNull{it !in setOf("A","E","I","O","U","Y","AA","AE","AH","AO","AW","AY","EH","ER","EY","IH","IY","OW","OY","UH","UW") }?.let{when(it){"B"->"P";"V"->"F";"G"->"K";"D"->"T";"ZH"->"SH";"Z"->"S";else->it}} ?: ""
  // Prioritize likely candidates, bounded indexed queries; never scan millions on a tap.
  val word=RhymeEngine.key(q.word).substringAfterLast(' ')
  val suffixBuckets=if(q.lang==lang && word.length>=3)listOf("suffix3=?" to listOf(word.takeLast(3)),"suffix2=?" to listOf(word.takeLast(2)))else emptyList()
  val buckets=suffixBuckets + if(type=="dissonance") listOf("ending=?" to listOf(ending)) else listOf("vowel=? AND ending=?" to listOf(v,ending),"vowel=?" to listOf(v),"ending=?" to listOf(ending))
  for((clause,params) in buckets){
   val args=mutableListOf(lang);args.addAll(params)
   val extra=if(syllables>0){args.add(syllables.toString());" AND syllables=?"}else ""
   val cursor=d.rawQuery("select marked from words where lang=? AND $clause$extra LIMIT 12000",args.toTypedArray())
   val batch=ArrayList<Entry>();cursor.use{while(it.moveToNext()){if(Thread.currentThread().isInterrupted)throw InterruptedException();RhymeEngine.slavic(it.getString(0),lang)?.let(batch::add)}};yieldAll(batch)
  }
 }
 fun close(){db?.close()}
}
