package com.stockcount.c3

import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes the stock count as a real .xlsx workbook (a zip of OOXML parts),
 * so no spreadsheet library is needed.
 */
object XlsxExporter {

    fun export(file: File, dateText: String, get: (cat: String, price: String, size: String) -> Int) {
        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", CONTENT_TYPES)
            entry("_rels/.rels", ROOT_RELS)
            entry("xl/workbook.xml", WORKBOOK)
            entry("xl/_rels/workbook.xml.rels", WORKBOOK_RELS)
            entry("xl/styles.xml", STYLES)
            entry("xl/worksheets/sheet1.xml", buildSheetXml(dateText, get))
        }
    }

    private fun colRef(index: Int): String {
        var n = index
        var s = ""
        do {
            s = ('A' + n % 26).toString() + s
            n = n / 26 - 1
        } while (n >= 0)
        return s
    }

    private fun esc(s: String) = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun buildSheetXml(dateText: String, get: (String, String, String) -> Int): String {
        val rows = StringBuilder()
        var r = 0

        // cells: value (String or Int) to bold flag
        fun addRow(cells: List<Pair<Any, Boolean>>) {
            r++
            if (cells.isEmpty()) {
                rows.append("<row r=\"$r\"/>")
                return
            }
            rows.append("<row r=\"$r\">")
            cells.forEachIndexed { i, (value, bold) ->
                val ref = colRef(i) + r
                val style = if (bold) " s=\"1\"" else ""
                when (value) {
                    is Int -> rows.append("<c r=\"$ref\"$style><v>$value</v></c>")
                    else -> {
                        val text = value.toString()
                        if (text.isEmpty()) rows.append("<c r=\"$ref\"$style/>")
                        else rows.append("<c r=\"$ref\" t=\"inlineStr\"$style><is><t>${esc(text)}</t></is></c>")
                    }
                }
            }
            rows.append("</row>")
        }

        addRow(listOf("C3 Stock Count" to true))
        addRow(listOf("Date: $dateText" to false))
        addRow(emptyList())
        addRow(
            listOf<Pair<Any, Boolean>>("Category" to true, "Price" to true) +
                SIZES.map { it as Any to true } + listOf("Total" as Any to true)
        )

        val grandPerSize = IntArray(SIZES.size)
        var grandTotal = 0

        CATEGORIES.forEach { cat ->
            val catPerSize = IntArray(SIZES.size)
            PRICES.forEach { price ->
                val values = SIZES.map { get(cat.id, price, it) }
                values.forEachIndexed { i, v -> catPerSize[i] += v }
                addRow(
                    listOf<Pair<Any, Boolean>>(cat.label to false, price to false) +
                        values.map { it as Any to false } +
                        listOf(values.sum() as Any to true)
                )
            }
            val catTotal = catPerSize.sum()
            catPerSize.forEachIndexed { i, v -> grandPerSize[i] += v }
            grandTotal += catTotal
            addRow(
                listOf<Pair<Any, Boolean>>("${cat.label} Total" to true, "" to false) +
                    catPerSize.map { it as Any to true } +
                    listOf(catTotal as Any to true)
            )
            addRow(emptyList())
        }

        addRow(
            listOf<Pair<Any, Boolean>>("GRAND TOTAL" to true, "" to false) +
                grandPerSize.map { it as Any to true } +
                listOf(grandTotal as Any to true)
        )

        val lastCol = 2 + SIZES.size + 1
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols><col min="1" max="1" width="18" customWidth="1"/><col min="2" max="2" width="10" customWidth="1"/><col min="3" max="$lastCol" width="8" customWidth="1"/></cols><sheetData>$rows</sheetData></worksheet>"""
    }

    private const val CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>"""

    private const val ROOT_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""

    private const val WORKBOOK = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Stock Count" sheetId="1" r:id="rId1"/></sheets></workbook>"""

    private const val WORKBOOK_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>"""

    private const val STYLES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""
}
