package com.rhymelab

data class WriterLineStat(
    val number: Int,
    val text: String,
    val syllables: Int,
    val ending: String
)

data class WriterAnalysis(
    val lines: List<WriterLineStat>,
    val repeatedEndings: Map<String, List<Int>>,
    val repeatedWords: Map<String, Int>,
    val repeatedPhrases: Map<String, List<Int>>,
    val duplicateLines: Map<String, List<Int>>,
    val syllableRange: Int
)

object WriterAssistant {
    private val ruVowels = "аеёиоуыэюяіїє"

    fun analyze(text: String): WriterAnalysis {
        val lines = text.lines().mapIndexedNotNull { index, raw ->
            val line = raw.trim()
            if (line.isBlank() || line.startsWith("[") || line.startsWith("(")) return@mapIndexedNotNull null
            val words = Regex("[\\p{L}’'-]+").findAll(line).map { it.value }.toList()
            if (words.isEmpty()) return@mapIndexedNotNull null
            val syllables = words.sumOf(::countSyllables)
            WriterLineStat(index + 1, line, syllables, normalize(words.last()))
        }
        val endings = lines.groupBy { it.ending }
            .filterValues { it.size > 1 }
            .mapValues { (_, rows) -> rows.map { it.number } }
        val wordCounts = Regex("[\\p{L}’'-]{3,}").findAll(text.lowercase())
            .map { normalize(it.value) }
            .filter { it.length >= 3 }
            .groupingBy { it }
            .eachCount()
            .filterValues { it >= 3 }
            .toSortedMap()
        val stopWords = setOf("и", "а", "но", "я", "ты", "он", "она", "мы", "вы", "the", "and", "but", "i", "you", "he", "she", "we", "they", "to", "of", "in", "on")
        val phraseLines = mutableMapOf<String, MutableSet<Int>>()
        lines.forEach { row ->
            val words = Regex("[\\p{L}’'-]+").findAll(row.text.lowercase())
                .map { normalize(it.value) }.toList()
            for (size in 2..minOf(4, words.size)) {
                for (start in 0..(words.size - size)) {
                    val phrase = words.subList(start, start + size).joinToString(" ")
                    if (words.subList(start, start + size).all { it in stopWords }) continue
                    phraseLines.getOrPut(phrase) { mutableSetOf() }.add(row.number)
                }
            }
        }
        val repeatedPhrases = phraseLines.filterValues { it.size > 1 }
            .mapValues { it.value.sorted() }.toSortedMap()
        val duplicateLines = lines.groupBy { normalize(it.text).replace(Regex("\\s+"), " ") }
            .filterValues { it.size > 1 }
            .mapValues { (_, rows) -> rows.map { it.number } }
        val counts = lines.map { it.syllables }
        val range = if (counts.size < 2) 0 else (counts.maxOrNull() ?: 0) - (counts.minOrNull() ?: 0)
        return WriterAnalysis(lines, endings, wordCounts, repeatedPhrases, duplicateLines, range)
    }

    fun countSyllables(word: String): Int {
        val value = normalize(word).replace("ё", "е")
        if (value.any { it in ruVowels }) return value.count { it in ruVowels }
        val groups = Regex("(?i)[aeiouy]+").findAll(value).count()
        if (groups == 0) return 0
        val silentE = value.length > 2 && value.endsWith("e") &&
            !value.endsWith("le") && groups > 1
        return (groups - if (silentE) 1 else 0).coerceAtLeast(1)
    }

    private fun normalize(value: String) = value.lowercase()
        .replace("ё", "е")
        .trim(' ', '.', ',', '!', '?', ':', ';', '"', '«', '»', '(', ')', '[', ']')
}
