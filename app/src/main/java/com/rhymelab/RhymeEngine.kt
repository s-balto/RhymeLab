package com.rhymelab

import kotlin.math.roundToInt

data class Entry(val word:String,val lang:String,val sounds:List<String>,val stress:Int,val syllables:Int){
 val tail get()=sounds.drop(stress)
}
data class Hit(val entry:Entry,val score:Int,val type:String,val tags:Set<String> = setOf(type))
object RhymeEngine {
 private val vowels=setOf("A","E","I","O","U","Y","AA","AE","AH","AO","AW","AY","EH","ER","EY","IH","IY","OW","OY","UH","UW")
 private fun vowel(s:String)=s in vowels
 fun english(word:String, transcription:String):Entry? {
  val raw=transcription.trim().split(Regex("\\s+")); val stress=raw.indexOfLast{it.endsWith("1")}.let{if(it<0)raw.indexOfLast{it.endsWith("2")}else it}; if(stress<0)return null
  return Entry(word,"en",raw.map{it.trimEnd('0','1','2').let{p->if(p=="Y")"J" else p}},stress,raw.count{it.lastOrNull()?.isDigit()==true})
 }
 private val ruMap=mapOf('а' to "A",'о' to "O",'е' to "E",'э' to "E",'и' to "I",'і' to "I",'ї' to "I",'ы' to "Y",'у' to "U",'я' to "A",'ю' to "U",'ё' to "O",'є' to "E",'б' to "B",'в' to "V",'г' to "G",'ґ' to "G",'д' to "D",'ж' to "ZH",'з' to "Z",'й' to "J",'к' to "K",'л' to "L",'м' to "M",'н' to "N",'п' to "P",'р' to "R",'с' to "S",'т' to "T",'ф' to "F",'х' to "KH",'ц' to "TS",'ч' to "CH",'ш' to "SH",'щ' to "SHCH")
 private val ukMap=ruMap+ ('г' to "H")
 fun slavic(word:String,lang:String):Entry? {
  val text=word.lowercase(); val chars=text.replace("\u0301",""); val v="аеёиоуыэюяіїє"; val marked=text.indexOf('\u0301')-1
  val si=if(marked>=0 && chars.getOrNull(marked) in v.toList())marked else if('ё' in chars)chars.indexOf('ё') else if(chars.count{it in v}==1)chars.indexOfFirst{it in v} else return null
  val sounds=mutableListOf<String>(); var stress=-1
  val map=if(lang=="uk")ukMap else ruMap
  for((i,c) in chars.withIndex()){
   if(c=='ь'){if(sounds.isNotEmpty()&&!vowel(sounds.last()))sounds[sounds.lastIndex]=sounds.last()+"'";continue}
   var p=map[c]?:continue
   if(c in "яюёєїє" && (i==0 || chars[i-1] in v || chars[i-1] in "ьъ'’"))sounds.add("J")
   else if(c in (if(lang=="ru")"яюёеи" else "яюєі") && sounds.isNotEmpty()&&!vowel(sounds.last())&&sounds.last() !in setOf("SH","ZH","TS","CH","J"))sounds[sounds.lastIndex]=sounds.last()+"'"
   if(i==si)stress=sounds.size
   if(lang=="ru"&&i!=si){if(c=='о'||c=='а')p="A"; if(c=='е'||c=='я')p="I"}
   if(lang=="uk"&&c=='и')p="Y"
   sounds.add(p)
  }
  if(lang=="ru"&&sounds.isNotEmpty()){val last=sounds.last();val d=mapOf("B" to "P","D" to "T","G" to "K","V" to "F","Z" to "S","ZH" to "SH");d[last.trimEnd('\'')]?.let{sounds[sounds.lastIndex]=it+if(last.endsWith("'"))"'" else ""}}
  if(stress<0)return null
  return Entry(word,lang,sounds,stress,chars.count{it in v})
 }
 private val bridge=mapOf("AA" to "A","AE" to "A","AH" to "A","AO" to "O","EH" to "E","IH" to "I","IY" to "I","UH" to "U","UW" to "U","OW" to "O","Y" to "Y","JH" to "ZH","HH" to "H","NG" to "N")
 private fun normalized(e:Entry,cross:Boolean):List<String> = if(!cross)e.sounds else e.sounds.flatMap { p -> when(p){"AY"->listOf("A","J");"AW"->listOf("A","U");"EY"->listOf("E","J");"OY"->listOf("O","J");else->listOf(bridge[p]?:p.trimEnd('\''))} }
 private fun tail(e:Entry,cross:Boolean):List<String> = normalized(e.copy(sounds=e.tail),cross)
 private val nearPairs=setOf(setOf("B","P"),setOf("D","T"),setOf("G","K"),setOf("V","F"),setOf("Z","S"),setOf("ZH","SH"),setOf("I","Y"),setOf("IH","IY"),setOf("AH","AA"),setOf("O","U"))
 private val nearMap=nearPairs.flatMap{p->p.map{v->v to (p-v)}}.groupBy({it.first},{it.second}).mapValues{it.value.flatten().toSet()}
 private fun cost(a:String,b:String):Double=when {a==b->0.0;a.trimEnd('\'')==b.trimEnd('\'')->0.25;nearMap[a]?.contains(b)==true->0.4;else->1.0}
 private fun similarity(a:List<String>,b:List<String>):Double {if(a.isEmpty()||b.isEmpty())return 0.0;var prev=DoubleArray(b.size+1){it.toDouble()};for(i in a.indices){val row=DoubleArray(b.size+1);row[0]=(i+1).toDouble();for(j in b.indices)row[j+1]=minOf(row[j]+1,prev[j+1]+1,prev[j]+cost(a[i],b[j]));prev=row};return 1.0-prev.last()/maxOf(a.size,b.size)}
 fun classify(a:Entry,b:Entry):Hit? {
 val cross=a.lang!=b.lang;val x=tail(a,cross);val y=tail(b,cross);val s=similarity(x,y);val av=x.filter(::vowel);val bv=y.filter(::vowel);val ac=x.filterNot(::vowel);val bc=y.filterNot(::vowel);val cv=similarity(ac,bc);val vv=similarity(av,bv)
 val type=when{x==y&&!cross->"exact";x==y&&cross->"near";av==bv&&av.isNotEmpty()->"assonance";cv>=0.8&&av!=bv&&ac.isNotEmpty()->"dissonance";s>=0.45->"near";else->return null}
 val tags=mutableSetOf(type);if(cross)tags.add("cross");if(type!="exact")tags.add("near")
 val pre=a.sounds.take(a.stress).asReversed().zip(b.sounds.take(b.stress).asReversed()).takeWhile{it.first==it.second}.map{it.first}
 if(!cross&&type=="exact"&&pre.isNotEmpty())tags.add("rich")
 if(!cross&&type=="exact"&&(av.size+pre.count(::vowel)>=2))tags.add("multi")
 if(b.word.contains(' '))tags.add("compound")
 val score=if(type=="exact"&&!cross)100 else ((s*.55+vv*.30+cv*.15)*99).roundToInt().coerceIn(0,99)
 return Hit(b,score,type,tags)
 }
 fun key(word:String)=word.replace("\u0301","").lowercase().trim()
 fun phrase(words:List<Entry>):Entry? {if(words.isEmpty()||words.any{it.lang!=words.last().lang})return null;val last=words.last();return Entry(words.joinToString(" "){it.word},last.lang,words.flatMap{it.sounds},words.first().stress,words.sumOf{it.syllables})}
 fun search(query:Entry,dict:List<Entry>,type:String="all",limit:Int=100,cross:Boolean=false,minScore:Int=0,syllables:Int=0,maxScore:Int=100):List<Hit> = searchSequence(query,dict.asSequence(),type,limit,cross,minScore,syllables,maxScore=maxScore)
 fun searchSequence(query:Entry,dict:Sequence<Entry>,type:String="all",limit:Int=100,cross:Boolean=false,minScore:Int=0,syllables:Int=0,deadlineNanos:Long=Long.MAX_VALUE,maxScore:Int=100):List<Hit> {
  if(limit<=0)return emptyList()
  val order=compareByDescending<Hit>{it.score}.thenByDescending{it.tags.size}.thenBy{it.entry.word}
  val heap=java.util.PriorityQueue<Hit>(order.reversed());val seen=mutableSetOf<String>()
  for(e in dict){if(System.nanoTime()>deadlineNanos)break;if(Thread.currentThread().isInterrupted)throw InterruptedException();if(!(cross||type=="cross"||e.lang==query.lang)||(e.lang==query.lang&&key(e.word)==key(query.word))||(syllables!=0&&e.syllables!=syllables))continue
   if(type in setOf("exact","rich","multi") && (query.lang!=e.lang || query.tail!=e.tail))continue;val h=classify(query,e)?:continue;if((type!="all"&&type !in h.tags)||(h.score<minScore||h.score>maxScore))continue
   val k=e.lang+":"+key(e.word);if(k in seen)continue
   if(heap.size<limit||order.compare(h,heap.peek())<0){if(heap.size==limit){val removed=heap.poll();seen.remove(removed.entry.lang+":"+key(removed.entry.word))};heap.add(h);seen.add(k)}
  }
  return heap.sortedWith(order)
 }

 fun searchCompoundPhrases(
  parts: List<Entry>,
  dict: Sequence<Entry>,
  limit: Int = 12,
  minScore: Int = 35,
  maxScore: Int = 100,
  deadlineNanos: Long = Long.MAX_VALUE
 ): List<Hit> {
  if (parts.size !in 2..4 || parts.any { it.lang != parts.first().lang } || limit <= 0) return emptyList()
  val words = ArrayList<Entry>()
  for (entry in dict) {
   if (System.nanoTime() > deadlineNanos) break
   if (!entry.word.contains(' ') && entry.lang == parts.first().lang) words.add(entry)
  }
  if (words.isEmpty()) return emptyList()
  val candidateLimit = when (parts.size) { 2 -> 48; 3 -> 16; else -> 10 }
  val choices = parts.map { part ->
   searchSequence(
    part, words.asSequence(), limit = candidateLimit,
    minScore = minScore, maxScore = maxScore, deadlineNanos = deadlineNanos
   )
  }
  if (choices.any { it.isEmpty() }) return emptyList()
  val query = phrase(parts) ?: return emptyList()
  val best = mutableMapOf<String, Hit>()
  val selected = ArrayList<Entry>(parts.size)
  fun combine(index: Int) {
   if (System.nanoTime() > deadlineNanos) return
   if (index == choices.size) {
    val candidate = phrase(selected) ?: return
    if (key(candidate.word) == key(query.word)) return
    val hit = classify(query, candidate) ?: return
    if (hit.score !in minScore..maxScore) return
    val id = candidate.lang + ":" + key(candidate.word)
    val old = best[id]
    if (old == null || hit.score > old.score) best[id] = hit
    return
   }
   for (match in choices[index]) {
    if (System.nanoTime() > deadlineNanos) break
    selected.add(match.entry)
    combine(index + 1)
    selected.removeAt(selected.lastIndex)
   }
  }
  combine(0)
  return best.values.sortedWith(compareByDescending<Hit> { it.score }.thenBy { it.entry.word }).take(limit)
 }

 fun searchCompoundPairs(
  parts: List<Entry>,
  dict: Sequence<Entry>,
  limit: Int = 12,
  minScore: Int = 35,
  maxScore: Int = 100,
  deadlineNanos: Long = Long.MAX_VALUE
 ): List<Hit> = searchCompoundPhrases(parts, dict, limit, minScore, maxScore, deadlineNanos)

 fun stressOptions(word:String,lang:String):List<Entry>{val w=key(word);return w.indices.filter{w[it] in "аеёиоуыэюяіїє"}.mapNotNull{slavic(w.substring(0,it+1)+"\u0301"+w.substring(it+1),lang)}}
}
