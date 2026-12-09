package com.rhymelab
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

class Lexicon(context: Context) {
    private val db: SQLiteDatabase? = if (context.assets.list("")?.contains("slavic.db") == true) {
        // Remove previous oversized database versions before copying the compact v5 file.
        File(context.filesDir, "slavic-v3.db").delete()
        File(context.filesDir, "slavic-v4.db").delete()
        val file = File(context.filesDir, "slavic-v5.db")
        if (!file.exists()) {
            val tmp = File(context.filesDir, "slavic-v5.tmp")
            context.assets.open("slavic.db").use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            check(tmp.renameTo(file))
        }
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
    } else null

    private fun toEntry(plain: String, stress: Int, lang: String): Entry? {
        if (plain.isEmpty() || stress !in plain.indices) return null
        val marked = plain.substring(0, stress + 1) + "\u0301" + plain.substring(stress + 1)
        return RhymeEngine.slavic(marked, lang)
    }

    fun available() = db != null

    fun lookup(word: String, lang: String): List<Entry> {
        val out = mutableListOf<Entry>()
        db?.rawQuery(
            "SELECT plain, stress FROM words WHERE lang=? AND plain=?",
            arrayOf(lang, RhymeEngine.key(word))
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                toEntry(cursor.getString(0), cursor.getInt(1), lang)?.let(out::add)
            }
        }
        return out
    }

    fun candidates(q: Entry, lang: String, type: String, syllables: Int): Sequence<Entry> = sequence {
        val database = db ?: return@sequence
        val vowel = when (q.sounds[q.stress]) {
            "AA", "AE", "AH", "AY", "AW" -> "A"
            "AO", "OW", "OY" -> "O"
            "EH", "EY", "ER" -> "E"
            "IH", "IY" -> "I"
            "UH", "UW" -> "U"
            else -> q.sounds[q.stress]
        }
        val ending = q.tail.asReversed()
            .map { it.trimEnd('\'') }
            .firstOrNull { it !in setOf("A", "E", "I", "O", "U", "Y", "AA", "AE", "AH", "AO", "AW", "AY", "EH", "ER", "EY", "IH", "IY", "OW", "OY", "UH", "UW") }
            ?.let {
                when (it) {
                    "B" -> "P"
                    "V" -> "F"
                    "G" -> "K"
                    "D" -> "T"
                    "ZH" -> "SH"
                    "Z" -> "S"
                    else -> it
                }
            } ?: ""

        val word = RhymeEngine.key(q.word).substringAfterLast(' ')
        val suffixBuckets = if (q.lang == lang && word.length >= 3) {
            listOf("substr(plain,-3)=?" to listOf(word.takeLast(3)))
        } else emptyList()
        val buckets = suffixBuckets + if (type == "dissonance") {
            val otherVowels = listOf("A", "E", "I", "O", "U", "Y").filter { it != vowel }
            val placeholders = otherVowels.joinToString(",") { "?" }
            listOf("vowel IN ($placeholders) AND ending=?" to (otherVowels + ending))
        } else {
            val allVowels = listOf("A", "E", "I", "O", "U", "Y")
            val placeholders = allVowels.joinToString(",") { "?" }
            listOf(
                "vowel=? AND ending=?" to listOf(vowel, ending),
                "vowel=?" to listOf(vowel),
                "vowel IN ($placeholders) AND ending=?" to (allVowels + ending)
            )
        }

        for ((clause, params) in buckets) {
            val args = mutableListOf(lang)
            args.addAll(params)
            val extra = if (syllables > 0) {
                args.add(syllables.toString())
                " AND syllables=?"
            } else ""
            val cursor = database.rawQuery(
                "SELECT plain, stress FROM words WHERE lang=? AND $clause$extra LIMIT 12000",
                args.toTypedArray()
            )
            val batch = ArrayList<Entry>()
            cursor.use {
                while (it.moveToNext()) {
                    if (Thread.currentThread().isInterrupted) throw InterruptedException()
                    toEntry(it.getString(0), it.getInt(1), lang)?.let(batch::add)
                }
            }
            yieldAll(batch)
        }
    }

    fun close() {
        db?.close()
    }
}
