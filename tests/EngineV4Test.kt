import com.rhymelab.RhymeEngine as E
import java.io.File
fun main(){
 val dict=File("app/src/main/assets/en.tsv").useLines{ls->ls.mapNotNull{val p=it.split('\t');if(p.size==2)E.english(p[0],p[1])else null}.toList()}
 val q=E.english("night","N AY1 T")!!;val start=System.nanoTime();val hits=E.searchSequence(q,dict.asSequence(),limit=100,deadlineNanos=start+8_000_000_000L)
 check(hits.isNotEmpty());check(hits.first().score==100);check(hits.any{it.entry.word=="light"});check(E.searchSequence(q,dict.asSequence(),deadlineNanos=0).isEmpty());println("4 v0.4 checks passed; ${dict.size} English entries, ${(System.nanoTime()-start)/1_000_000} ms")
}
