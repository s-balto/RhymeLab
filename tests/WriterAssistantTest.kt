package com.rhymelab

fun main() {
    val result = WriterAssistant.analyze("Я снова ищу свой свет\nИ город не даёт ответ\nЯ снова ищу свой свет")
    check(result.lines.size == 3)
    check(result.repeatedEndings["свет"] == listOf(1, 3))
    check(result.syllableRange >= 0)
    check(result.repeatedPhrases["я снова"] == listOf(1, 3))
    check(result.duplicateLines.values.any { it == listOf(1, 3) })
    check(WriterAssistant.countSyllables("вайб") == 1)
    check(WriterAssistant.countSyllables("night") == 1)
    check(WriterAssistant.countSyllables("beautiful") >= 2)
    println("WriterAssistant tests OK")
}
