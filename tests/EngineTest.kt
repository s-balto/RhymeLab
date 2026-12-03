import com.rhymelab.RhymeEngine
fun main(){
 val e=RhymeEngine
 fun ru(w:String)=e.slavic(w,"ru")!!
 fun uk(w:String)=e.slavic(w,"uk")!!
 check(e.classify(ru("мечта́"),ru("черта́"))!!.type=="exact")
 check(e.classify(ru("любо́вь"),ru("кро́вь"))!!.type=="exact")
 check(e.classify(uk("коха́ння"),uk("бажа́ння"))!!.type=="exact")
 check(e.classify(e.english("night","N AY1 T")!!,e.english("light","L AY1 T")!!)!!.type=="exact")
 check(ru("за́мок").tail!=ru("замо́к").tail)
 check(e.slavic("замок","ru")==null)
 check(e.classify(ru("сло́во"),ru("сла́ва"))!!.type=="dissonance")
 println("7 checks passed")
}
