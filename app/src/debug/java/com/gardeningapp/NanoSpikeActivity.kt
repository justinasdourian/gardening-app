@file:Suppress("all") // throwaway timing spike, never merged

package com.gardeningapp

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.widget.ScrollView
import android.widget.TextView
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.runBlocking
import java.io.File

class NanoSpikeActivity : Activity() {
    private lateinit var view: TextView
    private val log = StringBuilder()

    private fun say(line: String) {
        Log.i("NanoSpike", line)
        log.appendLine(line)
        runOnUiThread { view.text = log.toString() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        view = TextView(this).apply { textSize = 12f; setPadding(24, 48, 24, 24) }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(ScrollView(this).apply { addView(view) })
        val mode = intent.getStringExtra("mode") ?: "full"
        Thread { runBlocking { run(mode) } }.start()
    }

    private suspend fun run(mode: String) {
        val model = Generation.getClient()
        val t0 = SystemClock.elapsedRealtime()
        val status = runCatching { model.checkStatus() }
        say("status=${status.getOrNull()} err=${status.exceptionOrNull()} t=${SystemClock.elapsedRealtime() - t0}ms")
        val name = runCatching { model.getBaseModelName() }
        say("model=${name.getOrNull()} err=${name.exceptionOrNull()}")
        val s = status.getOrNull()
        if (s == null || s == 0) {
            say("NANO UNAVAILABLE")
            return
        }
        if (s != 3) {
            say("downloading...")
            runCatching { model.download().collect { say("dl: $it") } }.onFailure { say("dl failed: $it") }
        }
        val g = "sown in the ground"
        val i = "started indoors"
        val t = "bought transplant"
        val cases = listOf(
            Triple("tomato", "Sungold", i), Triple("tomato", "Sungold", t), Triple("tomato", "Brandywine", i),
            Triple("bush bean", "", g), Triple("carrot", "Danvers", g), Triple("carrot", "Nantes", g),
            Triple("lettuce", "", g), Triple("lettuce", "", i), Triple("lettuce", "", t),
            Triple("zucchini", "", g), Triple("zucchini", "", i), Triple("zucchini", "", t),
            Triple("sweet corn", "", g),
            Triple("basil", "", g), Triple("basil", "", i), Triple("basil", "", t),
            Triple("garlic", "", g),
            Triple("kale", "", g), Triple("kale", "", i), Triple("kale", "", t),
            Triple("cucumber", "", g), Triple("cucumber", "", i), Triple("cucumber", "", t),
            Triple("eggplant", "", i), Triple("eggplant", "", t),
            Triple("radish", "", g), Triple("spinach", "", g),
            Triple("sunflower", "", g), Triple("sunflower", "", i),
            Triple("pumpkin", "", g), Triple("pumpkin", "", t),
        )
        val csv = StringBuilder("rep,crop,variety,method,ms,json_ok,fields_ok,thin,transplant,fertStart,fertEvery,harvest,output\n")
        var n = 0
        val onlyRep = intent.getStringExtra("rep")?.toInt()
        for (rep in 1..2) for ((crop, variety, method) in cases) {
            if (onlyRep != null && rep != onlyRep) continue
            val prompt = PROMPT.replace("{crop}", crop).replace("{variety}", variety.ifEmpty { "none specified" })
                .replace("{method}", method).replace("{zone}", "7")
            var start = 0L
            var result: Result<String>
            var tries = 0
            do {
              start = SystemClock.elapsedRealtime()
              result = runCatching {
                val req = com.google.mlkit.genai.prompt.GenerateContentRequest
                    .builder(com.google.mlkit.genai.prompt.TextPart(prompt)).apply { maxOutputTokens = 250; temperature = 0f; topK = 1 }.build()
                model.generateContent(req).candidates.firstOrNull()?.text.orEmpty()
              }
              if (result.isFailure && tries < 6) { say("quota, wait 60s"); Thread.sleep(60_000) }
            } while (result.isFailure && ++tries <= 6)
            val ms = SystemClock.elapsedRealtime() - start
            val raw = result.getOrElse { "ERR $it" }
            val obj = runCatching {
                val j = raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)
                org.json.JSONObject(j)
            }.getOrNull()
            val keys = listOf("thinAtDays", "transplantAtDays", "fertilizeStartDays", "fertilizeEveryDays", "daysToHarvest")
            val vals = keys.map { k -> if (obj == null || !obj.has(k) || obj.isNull(k)) "" else obj.get(k).toString() }
            val fieldsOk = obj != null && keys.all { obj.has(it) }
            val text = raw.replace("\n", " ").replace("\"", "'")
            csv.appendLine("$rep,$crop,${variety.ifEmpty { "-" }},$method,$ms,${obj != null},$fieldsOk,${vals.joinToString(",")},\"$text\"")
            File(filesDir, "nano-v2-r${onlyRep ?: 0}.csv").writeText(csv.toString())
            say("r$rep $crop $variety [$method] ${ms}ms json=${obj != null} ${vals.joinToString("/")}")
            // pause every 10 calls so the usage quota recovers
            if (++n % 5 == 0) { say("pause 30s"); Thread.sleep(30_000) }
        }
        File(filesDir, "nano-v2-done.txt").writeText("done")
        say("DONE $mode")
    }
}

private val PROMPT = """You help a home vegetable gardener in USDA hardiness zone {zone} plan care for one crop. Answer with typical values for that crop and variety in that zone.

How she started it: {method}, one of
- "sown in the ground": seeds sown where they will grow
- "started indoors": seeds sown in pots or cells, moved to the garden later
- "bought transplant": a nursery seedling planted in the garden

Return ONLY a JSON object with these fields. Count all days from the day she sowed seed, or from the day she planted a bought transplant.
- "thinAtDays": days until seedlings should be thinned to the strongest one per spot (in the ground or in the pot). Use null only for a bought transplant or a crop that is never thinned.
- "transplantAtDays": days until a started-indoors seedling is ready to move to the garden. null unless started indoors.
- "fertilizeStartDays": days until the first side-dressing with fertilizer.
- "fertilizeEveryDays": days between side-dressings during the season. Every crop gets a number: light feeders long, heavy feeders short.
- "daysToHarvest": days until the first harvest is usually ready.

Example 1
Crop: beet, variety Detroit Dark Red, sown in the ground, zone 6
{"thinAtDays": 14, "transplantAtDays": null, "fertilizeStartDays": 21, "fertilizeEveryDays": 30, "daysToHarvest": 60}

Example 2
Crop: pepper, variety California Wonder, started indoors, zone 7
{"thinAtDays": 14, "transplantAtDays": 56, "fertilizeStartDays": 70, "fertilizeEveryDays": 21, "daysToHarvest": 135}

Example 3
Crop: broccoli, variety Calabrese, bought transplant, zone 8
{"thinAtDays": null, "transplantAtDays": null, "fertilizeStartDays": 21, "fertilizeEveryDays": 21, "daysToHarvest": 65}

Now answer for:
Crop: {crop}, variety {variety}, {method}, zone {zone}"""
