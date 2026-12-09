import com.rhymelab.Entry
import com.rhymelab.RhymeEngine as E

fun main() {
    val query = Entry("kat", "ru", listOf("K", "A", "T"), 1, 1)
    val candidates = buildList {
        repeat(40) { i -> add(Entry("exact_$i", "ru", listOf("B", "A", "T"), 1, 1)) }
        repeat(40) { i -> add(Entry("assonance_$i", "ru", listOf("B", "A", "D"), 1, 1)) }
        repeat(40) { i -> add(Entry("dissonance_$i", "ru", listOf("B", "E", "T"), 1, 1)) }
    }

    val all = E.searchSequence(query, candidates.asSequence(), type = "all", limit = 100)
    check(all.size == 100) { "Expected top 100 results, got ${all.size}" }
    check(all.any { it.score == 100 }) { "All mode should include exact rhymes" }
    check(all.any { it.score < 100 }) { "All mode should include non-exact rhymes when they fit the top 100" }

    // The key use case: a maximum score below 100 must remove every exact rhyme.
    val nonExact = E.searchSequence(
        query, candidates.asSequence(), type = "all", limit = 100, minScore = 0, maxScore = 99
    )
    check(nonExact.isNotEmpty()) { "Expected non-exact results below 100%" }
    check(nonExact.all { it.score < 100 }) { "The below-100 filter returned an exact rhyme" }

    val below60 = E.searchSequence(
        query, candidates.asSequence(), type = "all", limit = 100, minScore = 0, maxScore = 59
    )
    check(below60.isNotEmpty()) { "Expected results in the below-60 band" }
    check(below60.all { it.score in 0..59 }) { "Below-60 filter returned an out-of-band result" }

    for (threshold in listOf(60, 70, 80, 90, 100)) {
        val below = E.searchSequence(
            query, candidates.asSequence(), type = "all", limit = 100,
            minScore = 0, maxScore = threshold - 1
        )
        check(below.all { it.score < threshold }) {
            "Below-$threshold filter returned a result at or above its threshold"
        }
        check(below.none { it.score == 100 }) {
            "Below-$threshold filter must exclude exact 100% rhymes"
        }
    }

    val exactOnly = E.searchSequence(
        query, candidates.asSequence(), type = "all", limit = 100, minScore = 100, maxScore = 100
    )
    check(exactOnly.isNotEmpty() && exactOnly.all { it.score == 100 }) {
        "100% filter must return exact-score results only"
    }

    val exactType = E.searchSequence(query, candidates.asSequence(), type = "exact", limit = 100)
    check(exactType.isNotEmpty() && exactType.all { it.type == "exact" })

    val phraseA = E.phrase(listOf(
        Entry("моя", "ru", listOf("M", "A"), 1, 2),
        Entry("волна", "ru", listOf("V", "A", "N", "A"), 3, 2)
    ))!!
    val phraseB = E.phrase(listOf(
        Entry("твоя", "ru", listOf("T", "A"), 1, 2),
        Entry("война", "ru", listOf("V", "A", "N", "A"), 3, 2)
    ))!!
    check(phraseA.stress == 1) { "Compound phrase must start at the first word's stressed syllable" }
    val compoundHit = E.classify(phraseA, phraseB)
    check(compoundHit?.score == 100 && "compound" in compoundHit.tags) {
        "Compound phrases should be compared as full multisyllabic sequences"
    }

    val compoundSearch = E.searchSequence(
        phraseA, sequenceOf(phraseB), type = "compound", limit = 5, minScore = 90
    )
    check(compoundSearch.size == 1 && compoundSearch[0].entry.word == "твоя война") {
        "Compound search should return a matching multiword phrase"
    }

    val dynamicPairs = E.searchCompoundPairs(
        listOf(
            Entry("моя", "ru", listOf("M", "A"), 1, 2),
            Entry("волна", "ru", listOf("V", "A", "N", "A"), 3, 2)
        ),
        sequenceOf(
            Entry("твоя", "ru", listOf("T", "A"), 1, 2),
            Entry("война", "ru", listOf("V", "A", "N", "A"), 3, 2),
            Entry("страна", "ru", listOf("S", "T", "R", "A", "N", "A"), 4, 2),
            Entry("одна", "ru", listOf("A", "D", "N", "A"), 3, 2)
        ).asSequence(),
        limit = 8,
        minScore = 35
    )
    check(dynamicPairs.any { it.entry.word == "твоя война" && it.score == 100 }) {
        "Dynamic two-word phrase search should combine independently matched word pairs"
    }

    val triplePhrase = E.searchCompoundPhrases(
        listOf(
            Entry("моя", "ru", listOf("M", "A"), 1, 2),
            Entry("тихая", "ru", listOf("T", "I", "KH", "A"), 1, 3),
            Entry("волна", "ru", listOf("V", "A", "N", "A"), 3, 2)
        ),
        sequenceOf(
            Entry("твоя", "ru", listOf("T", "A"), 1, 2),
            Entry("лихая", "ru", listOf("L", "I", "KH", "A"), 1, 3),
            Entry("война", "ru", listOf("V", "A", "N", "A"), 3, 2)
        ),
        limit = 8,
        minScore = 35
    )
    check(triplePhrase.any { it.entry.word == "твоя лихая война" }) {
        "Dynamic three-word phrase search should combine matches for all three words"
    }

    println("Rhyme score-band and dynamic compound tests passed")
}
