import com.rhymelab.RhymeEngine as E
fun main(){
 fun ru(s:String)=E.slavic(s,"ru")!!
 fun en(s:String,p:String)=E.english(s,p)!!
 val a=ru("доро́га");val b=ru("трево́га")
 check("multi" in E.classify(a,b)!!.tags)
 check("rich" in E.classify(ru("мечта́"),ru("черта́"))!!.tags)
 val night=en("night","N AY1 T");val light=en("light","L AY1 T")
 val phrase=E.phrase(listOf(en("at","AE1 T"),night))!!
 check(phrase.syllables==2)
 check("compound" in E.classify(light,phrase)!!.tags)
 val cross=E.classify(en("time","T AY1 M"),ru("та́йм"))!!
 check("cross" in cross.tags && cross.type!="exact")
 check(E.search(light,listOf(night,phrase),"compound").single().entry==phrase)
 check(E.search(light,listOf(night,phrase),syllables=1).single().entry==night)
 check(E.search(light,listOf(night,phrase),minScore=100).size==2)
 check(E.search(night,listOf(night)).isEmpty())
 println("9 v0.2 checks passed")
}
