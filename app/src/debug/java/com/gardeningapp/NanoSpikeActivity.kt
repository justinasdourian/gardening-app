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
        val crops = listOf(
            "tomato Sungold", "bush bean", "carrot Danvers", "lettuce", "zucchini", "sweet corn", "basil",
            "garlic", "kale", "cucumber", "pepper", "radish", "spinach", "sunflower", "pumpkin",
        )
        val csv = StringBuilder("mode,run,crop,ms,ok,output\n")
        val reps = if (mode == "cold") 0 else 3
        // First call in a fresh process, no warmup: this is the cold number.
        val order = mutableListOf("0" to crops[0])
        if (mode != "cold") {
            for (r in 1..reps) crops.forEach { order += r.toString() to it }
        }
        var first = true
        for ((r, crop) in order) {
            val prompt = "You are a gardening assistant. For the crop \"$crop\" grown in USDA Zone 7, reply with ONLY a JSON " +
                "object, no other text: {\"daysToMaturity\": <integer days from sowing or transplant to first harvest>, " +
                "\"daysToThin\": <integer days after sowing to thin seedlings, or null if not needed>, " +
                "\"feedEveryDays\": <integer days between feedings, or null>}"
            val start = SystemClock.elapsedRealtime()
            val result = runCatching { run {
                val req = com.google.mlkit.genai.prompt.GenerateContentRequest
                    .builder(com.google.mlkit.genai.prompt.TextPart(prompt)).apply { maxOutputTokens = 200; temperature = 0f; topK = 1 }.build()
                val c = model.generateContent(req).candidates.firstOrNull()
                "[fin=${c?.finishReason}] " + c?.text.orEmpty()
            } }
            val ms = SystemClock.elapsedRealtime() - start
            val text = result.getOrElse { "ERR $it" }.replace("\n", " ").replace("\"", "'")
            val ok = text.contains("feedEveryDays") && text.contains("}")
            val tag = if (first) "cold" else "warm"
            first = false
            csv.appendLine("$tag,$r,${crop.replace(",", " ")},$ms,$ok,\"$text\"")
            say("$tag r$r $crop ${ms}ms ok=$ok $text")
        }
        File(filesDir, "nano-$mode.csv").writeText(csv.toString())
        say("DONE $mode")
    }
}
