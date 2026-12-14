package com.gardeningapp.data.scan

import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val fields = listOf(
    "source", "crop", "variety", "year", "seedCount", "netWeight", "daysToMaturity", "daysToEmerge",
    "seedDepth", "plantSpacing", "rowSpacing", "sun",
)

/**
 * Scores the parser, and Gemini Nano's answers when present, against the spike's truth table. Runs only when
 * SCAN_SPIKE_DIR names a folder holding `truth.csv` and the harness's `ocr.json`; the photos and results stay
 * outside the repo.
 */
@RunWith(RobolectricTestRunner::class)
class ScanSpikeScoreTest {
    @Test
    fun `score the sample packets`() {
        val dir = System.getenv("SCAN_SPIKE_DIR")?.let(::File)
        assumeTrue(dir != null && File(dir, "ocr.json").exists())
        requireNotNull(dir)
        val truth = readCsv(File(dir, "truth.csv"))
        val photos = JSONArray(File(dir, "ocr.json").readText()).let { all -> List(all.length(), all::getJSONObject) }
            .associateBy { it.getString("file") }
        val parser = PacketTextParser()

        val parsed = truth.associate { row ->
            val front = lines(photos.getValue(row.getValue("frontFile")))
            val back = lines(photos.getValue(row.getValue("backFile")))
            row.getValue("packet") to parser.parse(front, back).asMap()
        }
        score(dir, "parser", truth, parsed)
        File(dir, "nano.json").takeIf { it.exists() }?.let { file ->
            val raw = nanoAnswers(file)
            val tidied = raw.mapValues { (_, answer) -> answer.mapValues { (field, value) -> tidy(field, value) } }
            // The parser's value where it has one, Nano's where it doesn't.
            val both = parsed.mapValues { (packet, draft) ->
                draft.mapValues { (field, value) -> value ?: tidied[packet]?.get(field) }
            }
            score(dir, "nano-raw", truth, raw)
            score(dir, "nano", truth, tidied)
            score(dir, "parser-then-nano", truth, both)
        }
        writePrompts(dir, truth, photos)
    }

    private fun score(
        dir: File,
        method: String,
        truth: List<Map<String, String>>,
        results: Map<String, Map<String, String?>>,
    ) {
        val report = StringBuilder()
        val csv = StringBuilder("packet,method,${fields.joinToString(",")}\n")
        for (field in fields) {
            val printed = truth.filter { it.getValue(field).isNotBlank() }
            val wrong = printed.filterNot {
                results[it.getValue("packet")]?.get(field).orEmpty().equals(it.getValue(field), ignoreCase = true)
            }
            report.appendLine("$field ${printed.size - wrong.size}/${printed.size}")
            for (row in wrong) {
                val packet = row.getValue("packet")
                report.appendLine("    $packet want '${row.getValue(field)}' got '${results[packet]?.get(field)}'")
            }
        }
        for (row in truth) {
            val packet = row.getValue("packet")
            val values = fields.joinToString(",") { "\"${results[packet]?.get(it).orEmpty().replace("\"", "\"\"")}\"" }
            csv.appendLine("$packet,$method,$values")
        }
        File(dir, "score-$method.txt").writeText(report.toString())
        File(dir, "results-$method.csv").writeText(csv.toString())
    }

    private fun lines(photo: JSONObject): List<OcrLine> {
        val blocks = photo.getJSONArray("blocks")
        return (0 until blocks.length()).flatMap { index ->
            val lines = blocks.getJSONObject(index).getJSONArray("lines")
            List(lines.length()) { lines.getJSONObject(it) }.map {
                val (left, top) = it.getInt("left") to it.getInt("top")
                val angle = it.getDouble("angle").toFloat()
                OcrLine(it.getString("text"), left, top, it.getInt("right"), it.getInt("bottom"), angle)
            }
        }
    }

    private fun PacketDraft.asMap(): Map<String, String?> = mapOf(
        "source" to source, "crop" to crop, "variety" to variety, "year" to year, "seedCount" to seedCount,
        "netWeight" to netWeight, "daysToMaturity" to daysToMaturity, "daysToEmerge" to daysToEmerge,
        "seedDepth" to seedDepth, "plantSpacing" to plantSpacing, "rowSpacing" to rowSpacing, "sun" to sun,
    )

    /** Puts a model's free-form answer into the stored form, as the app would have to. */
    private fun tidy(field: String, value: String?): String? {
        if (value == null) return null
        val text = normalizePacketText(value).trim()
        val bare = if (text.matches(Regex("[\\d/.-]+"))) "$text in" else text
        return when (field) {
            "seedDepth", "rowSpacing" -> ValueKind.LENGTH.find(bare) ?: text

            "plantSpacing" -> ValueKind.SPACING.find(if (bare.contains("seed")) "$bare\"" else bare) ?: text

            "netWeight" -> text.replace(Regex("(?<=\\d) ?(grams?|gm|g)$"), " g").replace(Regex("(?<=\\d) ?mg$"), " mg")

            "source" ->
                PacketNames.seedHouses.entries
                    .firstOrNull { text.contains(it.key, ignoreCase = true) }?.value ?: text

            "daysToEmerge", "daysToMaturity" -> text.replace(" ", "")

            else -> text
        }
    }

    private fun nanoAnswers(file: File): Map<String, Map<String, String?>> {
        val answers = JSONArray(file.readText())
        return List(answers.length(), answers::getJSONObject).associate { result ->
            val text = result.optString("answer")
            val json = runCatching { JSONObject(text.substring(text.indexOf('{'), text.lastIndexOf('}') + 1)) }
                .getOrDefault(JSONObject())
            result.getString("packet") to fields.associateWith { field ->
                if (json.isNull(field)) null else json.optString(field)
            }
        }
    }

    private fun writePrompts(dir: File, truth: List<Map<String, String>>, photos: Map<String, JSONObject>) {
        val prompts = JSONObject()
        for (row in truth) {
            val front = lines(photos.getValue(row.getValue("frontFile"))).joinToString("\n") { it.text }
            val back = lines(photos.getValue(row.getValue("backFile"))).joinToString("\n") { it.text }
            prompts.put(row.getValue("packet"), "$INSTRUCTIONS\n\nFRONT:\n$front\n\nBACK:\n$back")
        }
        File(dir, "prompts.json").writeText(prompts.toString(1))
    }

    private fun readCsv(file: File): List<Map<String, String>> {
        val rows = file.readLines().filter { it.isNotBlank() }.map(::splitCsv)
        return rows.drop(1).map { row -> rows.first().zip(row).toMap() }
    }

    private fun splitCsv(line: String): List<String> {
        val cells = mutableListOf(StringBuilder())
        var isQuoted = false
        for (char in line) {
            when {
                char == '"' -> isQuoted = !isQuoted
                char == ',' && !isQuoted -> cells.add(StringBuilder())
                else -> cells.last().append(char)
            }
        }
        return cells.map { it.toString() }
    }

    private companion object {
        const val INSTRUCTIONS =
            "Below is text read by OCR from a seed packet. Reply with only a JSON object with these keys: " +
                "source (seed brand on the front), crop, variety, year (the packed-for year, 4 digits), seedCount, " +
                "netWeight (like \"1.5 g\"), daysToMaturity (like \"60\" or \"60-70\"), " +
                "daysToEmerge (like \"6-12\"), seedDepth (like \"1/2 in\"), " +
                "plantSpacing (like \"4 in\" or \"3 seeds every 4 in\"), rowSpacing (like \"18 in\"), " +
                "sun (like \"Full sun\"). Use null for anything not printed. Never guess."
    }
}
