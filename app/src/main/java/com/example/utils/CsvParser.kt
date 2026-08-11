package com.example.utils

import com.example.data.model.FlashcardEntity
import java.io.InputStream
import java.io.InputStreamReader

object CsvParser {

    fun parseCsv(
        inputStream: InputStream,
        deckId: Long,
        cardsPerChapter: Int = 20,
        customChapterNames: Map<Int, String> = emptyMap()
    ): List<FlashcardEntity> {
        val text = InputStreamReader(inputStream, Charsets.UTF_8).use { it.readText() }
        return parseCsvText(text, deckId, cardsPerChapter, customChapterNames)
    }

    fun parseCsvText(
        csvText: String,
        deckId: Long,
        cardsPerChapter: Int = 20,
        customChapterNames: Map<Int, String> = emptyMap()
    ): List<FlashcardEntity> {
        val rawLines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (rawLines.isEmpty()) return emptyList()

        // Auto-detect delimiter from the first non-empty line
        val sampleLine = rawLines.first()
        val delimiter = when {
            sampleLine.contains('\t') -> '\t'
            sampleLine.contains(';') -> ';'
            else -> ','
        }

        val cards = mutableListOf<FlashcardEntity>()

        rawLines.forEachIndexed { index, line ->
            // Skip header row if present
            if (index == 0 && isHeaderRow(line, delimiter)) {
                return@forEachIndexed
            }

            val tokens = parseLine(line, delimiter)
            if (tokens.isEmpty()) return@forEachIndexed

            val flashcard = when (tokens.size) {
                1 -> {
                    val q = tokens[0].trim()
                    if (q.isNotEmpty()) {
                        FlashcardEntity(
                            deckId = deckId,
                            germanQuestion = q,
                            englishQuestion = "",
                            germanAnswer = q,
                            englishAnswer = ""
                        )
                    } else null
                }
                2 -> {
                    // Front, Back
                    val q = tokens[0].trim()
                    val a = tokens[1].trim()
                    if (q.isNotEmpty() || a.isNotEmpty()) {
                        FlashcardEntity(
                            deckId = deckId,
                            germanQuestion = q,
                            englishQuestion = "",
                            germanAnswer = a,
                            englishAnswer = ""
                        )
                    } else null
                }
                3 -> {
                    // German Q, German A, English Translation
                    val gq = tokens[0].trim()
                    val ga = tokens[1].trim()
                    val ea = tokens[2].trim()
                    if (gq.isNotEmpty() || ga.isNotEmpty()) {
                        FlashcardEntity(
                            deckId = deckId,
                            germanQuestion = gq,
                            englishQuestion = "",
                            germanAnswer = ga,
                            englishAnswer = ea
                        )
                    } else null
                }
                else -> {
                    // 4 or more columns: GQ, EQ, GA, EA
                    val gq = tokens[0].trim()
                    val eq = tokens[1].trim()
                    val ga = tokens[2].trim()
                    val ea = tokens[3].trim()
                    if (gq.isNotEmpty() || ga.isNotEmpty()) {
                        FlashcardEntity(
                            deckId = deckId,
                            germanQuestion = gq,
                            englishQuestion = eq,
                            germanAnswer = ga,
                            englishAnswer = ea
                        )
                    } else null
                }
            }

            flashcard?.let { cards.add(it) }
        }

        val safeCardsPerChapter = if (cardsPerChapter <= 0) 20 else cardsPerChapter
        return cards.mapIndexed { idx, card ->
            val cIdx = idx / safeCardsPerChapter
            val sOrd = idx % safeCardsPerChapter
            val cName = customChapterNames[cIdx]?.ifBlank { null }
            card.copy(
                chapterIndex = cIdx,
                chapterName = cName,
                sortOrder = sOrd
            )
        }
    }

    private fun isHeaderRow(line: String, delimiter: Char): Boolean {
        val lower = line.lowercase()
        return lower.contains("question") || lower.contains("answer") ||
                lower.contains("front") || lower.contains("back") ||
                lower.contains("german") || lower.contains("english") ||
                lower.contains("term") || lower.contains("definition")
    }

    private fun parseLine(line: String, delimiter: Char): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false

        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    tokens.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        tokens.add(sb.toString())
        return tokens
    }

    fun exportToCsv(cards: List<FlashcardEntity>): String {
        val sb = StringBuilder()
        sb.append("German Question,English Question,German Answer,English Answer\n")
        for (card in cards) {
            sb.append("\"${card.germanQuestion.replace("\"", "\"\"")}\",")
            sb.append("\"${card.englishQuestion.replace("\"", "\"\"")}\",")
            sb.append("\"${card.germanAnswer.replace("\"", "\"\"")}\",")
            sb.append("\"${card.englishAnswer.replace("\"", "\"\"")}\"\n")
        }
        return sb.toString()
    }
}

