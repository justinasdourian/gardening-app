package com.gardeningapp.scanspike

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.TextView
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * Throwaway measurement harness for the seed packet scanning spike. It reads the photos in the app's external
 * files dir under `scan/` and writes `ocr.json` (ML Kit text recognition), or with `--es mode nano`, reads
 * `ocr.json` and writes `nano.json` (Gemini Nano through the ML Kit Prompt API). No network use of its own.
 */
class ScanSpikeActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        status = TextView(this).apply { setPadding(PADDING, PADDING * 3, PADDING, PADDING) }
        setContentView(status)
        val dir = File(requireNotNull(getExternalFilesDir(null)), "scan")
        val isNano = intent.getStringExtra("mode") == "nano"
        scope.launch {
            val result = runCatching { if (isNano) runNano(dir) else runOcr(dir) }
            report(result.fold({ "DONE $it" }, { "FAILED $it" }))
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun report(message: String) {
        Log.i(TAG, message)
        runOnUiThread { status.text = message }
    }

    private fun runOcr(dir: File): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val photos = dir.listFiles { file -> file.extension.lowercase() == "jpg" }.orEmpty().sortedBy { it.name }
        val results = JSONArray()
        for ((index, photo) in photos.withIndex()) {
            val start = System.currentTimeMillis()
            val image = InputImage.fromFilePath(this, Uri.fromFile(photo))
            val text = Tasks.await(recognizer.process(image))
            val millis = System.currentTimeMillis() - start
            val blocks = JSONArray()
            for (block in text.textBlocks) {
                val lines = JSONArray()
                for (line in block.lines) {
                    val box = requireNotNull(line.boundingBox) { "Line without a box" }
                    lines.put(
                        JSONObject().put("text", line.text).put("left", box.left).put("top", box.top)
                            .put("right", box.right).put("bottom", box.bottom).put("angle", line.angle.toDouble()),
                    )
                }
                blocks.put(JSONObject().put("lines", lines))
            }
            results.put(
                JSONObject().put("file", photo.name).put("width", image.width).put("height", image.height)
                    .put("millis", millis).put("blocks", blocks),
            )
            report("OCR ${index + 1}/${photos.size}")
        }
        File(dir, "ocr.json").writeText(results.toString(1))
        return "OCR of ${photos.size} photos"
    }

    private suspend fun runNano(dir: File): String {
        val model = Generation.getClient()
        prepare(model)
        val packets = JSONObject(File(dir, "prompts.json").readText())
        val results = JSONArray()
        for ((index, name) in packets.keys().asSequence().toList().sorted().withIndex()) {
            val request = generateContentRequest(TextPart(packets.getString(name))) {
                temperature = 0f
                topK = 1
                maxOutputTokens = MAX_ANSWER_TOKENS
            }
            var start = System.currentTimeMillis()
            var answer = runCatching { model.generateContent(request).candidates.first() }
            var attempts = 1
            // AICore meters each app, so a refused request is retried after a wait.
            while (answer.isFailure && attempts++ < MAX_ATTEMPTS) {
                delay(QUOTA_WAIT_MILLIS)
                start = System.currentTimeMillis()
                answer = runCatching { model.generateContent(request).candidates.first() }
            }
            val result = JSONObject().put("packet", name).put("millis", System.currentTimeMillis() - start)
            answer.onSuccess {
                result.put("answer", it.text).put("finish", it.finishReason)
            }.onFailure { result.put("error", it.toString()) }
            results.put(result)
            File(dir, "nano.json").writeText(results.toString(1))
            report("Nano ${index + 1}/${packets.length()}")
        }
        return "Nano on ${results.length()} packets"
    }

    private suspend fun prepare(model: GenerativeModel) {
        val featureStatus = model.checkStatus()
        report("Nano status $featureStatus")
        check(featureStatus != FeatureStatus.UNAVAILABLE) { "Gemini Nano is unavailable on this device" }
        if (featureStatus != FeatureStatus.AVAILABLE) {
            model.download().collect { download ->
                if (download is DownloadStatus.DownloadFailed) throw download.e
                report("Nano download $download")
            }
        }
    }

    private companion object {
        const val TAG = "ScanSpike"
        const val PADDING = 48
        const val MAX_ANSWER_TOKENS = 1024
        const val MAX_ATTEMPTS = 8
        const val QUOTA_WAIT_MILLIS = 30_000L
    }
}
