package com.budgetbuddy.app.csv

import java.io.IOException
import java.io.StringReader
import java.io.UncheckedIOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.text.Normalizer

import org.apache.commons.csv.CSVFormat

/** The table of a CSV: [header] and then [rows] with the same number of cells. */
class CsvTable private constructor(
    val header: List<String>,
    val rows: List<List<String>>,
) {
    /**
     * Finds a column out of [taken]: the first one with one of [names] in its header or, if there is none, the
     * first one where [fits] accepts its cells that are not empty.
     */
    fun find(
        names: List<String>,
        taken: Collection<Int>,
        fits: (List<String>) -> Boolean,
    ): Int? {
        val free = header.indices.filter { it !in taken }
        return names.firstNotNullOfOrNull { name -> free.firstOrNull { header[it].plain().contains(name) } }
            ?: free.firstOrNull { column -> fits(rows.map { it[column] }.filter { it.isNotEmpty() }) }
    }

    companion object {
        private val DELIMITERS = listOf(';', ',', '\t')

        /** Null if it has no table with two columns or more. [isData] tells the rows from what is before them. */
        fun read(
            bytes: ByteArray,
            isData: (List<String>) -> Boolean,
        ): CsvTable? {
            val text = decode(bytes).removePrefix("\uFEFF")
            return DELIMITERS.mapNotNull { table(text, it, isData) }.maxByOrNull {
                it.header.size *
                    it.rows.size.coerceAtMost(10)
            }
        }

        /** Whether [read] understands more than half of the cells. */
        fun mostly(read: (String) -> Any?): (List<String>) -> Boolean =
            { cells -> cells.isNotEmpty() && cells.count { read(it) != null } * 2 > cells.size }

        /** UTF-8 if it is valid, and if not the encoding most Spanish banks use. */
        private fun decode(bytes: ByteArray): String =
            try {
                Charsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString()
            } catch (_: CharacterCodingException) {
                String(bytes, Charset.forName("windows-1252"))
            }

        /** The lines with the most usual number of cells: banks write a title or a summary around the table. */
        private fun table(
            text: String,
            delimiter: Char,
            isData: (List<String>) -> Boolean,
        ): CsvTable? {
            val format =
                CSVFormat.DEFAULT
                    .builder()
                    .setDelimiter(delimiter)
                    .setIgnoreEmptyLines(true)
                    .setTrim(true)
                    .get()
            val lines =
                try {
                    format.parse(StringReader(text)).use { parser -> parser.map { it.toList() } }
                } catch (_: IOException) {
                    return null
                } catch (_: UncheckedIOException) {
                    return null
                }
            val width =
                lines
                    .filter { it.size > 1 }
                    .groupingBy { it.size }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: return null
            val table = lines.filter { line -> line.size == width && line.any { it.isNotEmpty() } }
            // A title can have as many cells as the table, so the header is the line just before the first data.
            val firstData = table.indexOfFirst(isData).takeIf { it >= 0 } ?: 1
            val header = table.getOrNull(firstData - 1) ?: List(width) { "" }
            return CsvTable(header, table.drop(firstData))
        }

        /** In lower case and without accents. */
        fun String.plain(): String = Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
    }
}
