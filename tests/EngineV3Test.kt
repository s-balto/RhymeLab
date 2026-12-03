import com.rhymelab.RhymeEngine as E
fun main(){
 val options=E.stressOptions("замок","ru");check(options.map{it.word}==listOf("за́мок","замо́к"));check(options[0].tail!=options[1].tail)
 val q=E.slavic("мечта́","ru")!!;val d=listOf("черта́","пустота́","высота́","вода́").map{E.slavic(it,"ru")!!};check(E.searchSequence(q,d.asSequence(),limit=2).size==2);check(E.searchSequence(q,(d+d).asSequence(),limit=10).size==4);println("4 v0.3 checks passed")
}
