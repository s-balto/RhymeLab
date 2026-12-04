import com.rhymelab.Entry
import com.rhymelab.RhymeEngine as E
fun main(){
 val q=Entry("query","ru",listOf("K","A","T"),1,1)
 val candidates=buildList {
  repeat(40){i->add(Entry("exact_$i","ru",listOf("B","A","T"),1,1))}
  repeat(40){i->add(Entry("assonance_$i","ru",listOf("B","A","D"),1,1))}
  repeat(40){i->add(Entry("dissonance_$i","ru",listOf("B","E","T"),1,1))}
 }
 val all=E.searchSequence(q,candidates.asSequence(),type="all",limit=100)
 check(all.size==100) { "Expected 100 balanced hits, got ${all.size}" }
 check(all.count{it.type=="exact"}==25) { "Exact bucket was not capped at 25" }
 check(all.count{it.type=="assonance"}==25) { "Assonance bucket was not capped at 25" }
 check(all.count{it.type=="dissonance"}==25) { "Dissonance bucket was not capped at 25" }
 check(all.any{it.score<100}) { "All mode still hides non-exact matches" }
 val exact=E.searchSequence(q,candidates.asSequence(),type="exact",limit=100)
 check(exact.isNotEmpty() && exact.all{it.type=="exact"})
 println("Rhyme diversity regression test passed")
}
