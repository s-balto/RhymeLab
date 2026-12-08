package com.rhymelab

import android.content.Context
import java.util.Locale

data class SlangEntry(
    val word: String,
    val language: String,
    val meaning: String,
    val category: String,
    val variants: List<String>,
    val era: String,
    val register: String,
    val genres: List<String>,
    val status: String
)

/**
 * Small curated offline slang lexicon for lyric writers.
 * Russian and English only in this release. TSV is bundled as an Android asset.
 */
class SlangLexicon(context: Context) {
    private val entries: List<SlangEntry> = context.assets.open("slang.tsv")
        .bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.drop(1).mapNotNull { line ->
                val p = line.split('\t')
                if (p.size < 9) null else SlangEntry(
                    word = p[0].trim(),
                    language = p[1].trim(),
                    meaning = p[2].trim(),
                    category = p[3].trim(),
                    variants = p[4].split('|').map(String::trim).filter(String::isNotBlank),
                    era = p[5].trim(),
                    register = p[6].trim(),
                    genres = p[7].split('|').map(String::trim).filter(String::isNotBlank),
                    status = p[8].trim()
                )
            }.toList()
        }

    fun count(): Int = entries.size

    fun search(query: String, language: String = "all", category: String = "all", limit: Int = 80): List<SlangEntry> {
        val q = normalize(query)
        return entries.asSequence()
            .filter { language == "all" || it.language == language }
            .filter { category == "all" || it.category == category }
            .filter { q.isBlank() || listOf(it.word, it.meaning).plus(it.variants).any { value -> normalize(value).contains(q) } }
            .sortedWith(compareBy<SlangEntry>({ if (q.isNotBlank() && normalize(it.word) == q) 0 else 1 }, { it.word }))
            .take(limit)
            .toList()
    }

    fun categories(language: String = "all"): List<String> =
        entries.asSequence().filter { language == "all" || it.language == language }
            .map { it.category }.distinct().sorted().toList()

    private fun normalize(value: String): String = value.trim().lowercase(Locale.ROOT)
        .replace('ё', 'е').replace(Regex("\\s+"), " ")
}
