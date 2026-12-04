package com.rhymelab

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

data class SynonymGroup(
    val name: String,
    val definition: String,
    val synonyms: List<String>,
    val similars: List<String>
)

/**
 * Independent offline thesaurus. It does not read or modify the rhyme lexicon.
 */
class SynonymLexicon(context: Context) {
    private val db: SQLiteDatabase? = if (context.assets.list("")?.contains("synonyms.db") == true) {
        val file = File(context.filesDir, "synonyms-v1.db")
        if (!file.exists()) {
            val temp = File(context.filesDir, "synonyms-v1.tmp")
            context.assets.open("synonyms.db").use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            check(temp.renameTo(file))
        }
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
    } else null

    fun available() = db != null

    fun search(query: String, limit: Int = 40): List<SynonymGroup> {
        val database = db ?: return emptyList()
        val normalized = query.trim().lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ")
        if (normalized.isBlank()) return emptyList()
        val ids = mutableListOf<Long>()
        database.rawQuery(
            """SELECT DISTINCT g.id FROM groups g
               LEFT JOIN terms t ON t.group_id = g.id
               WHERE g.normalized LIKE ? OR t.normalized LIKE ?
               ORDER BY CASE WHEN g.normalized = ? THEN 0 ELSE 1 END, g.name
               LIMIT ?""",
            arrayOf("$normalized%", "$normalized%", normalized, limit.toString())
        ).use { cursor -> while (cursor.moveToNext()) ids.add(cursor.getLong(0)) }

        return ids.mapNotNull { id ->
            var name = ""
            var definition = ""
            database.rawQuery(
                "SELECT name, definition FROM groups WHERE id=?",
                arrayOf(id.toString())
            ).use { cursor ->
                if (!cursor.moveToFirst()) return@mapNotNull null
                name = cursor.getString(0)
                definition = cursor.getString(1)
            }
            val synonyms = mutableListOf<String>()
            val similars = mutableListOf<String>()
            database.rawQuery(
                "SELECT term, relation FROM terms WHERE group_id=? ORDER BY rowid",
                arrayOf(id.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "synonym") synonyms.add(cursor.getString(0))
                    else similars.add(cursor.getString(0))
                }
            }
            SynonymGroup(name, definition, synonyms.distinct(), similars.distinct())
        }
    }

    fun close() { db?.close() }
}
