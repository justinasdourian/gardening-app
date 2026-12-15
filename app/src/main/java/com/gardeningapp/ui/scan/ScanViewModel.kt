package com.gardeningapp.ui.scan

import android.graphics.Bitmap
import androidx.core.graphics.scale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.CropRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.scan.PacketReader
import com.gardeningapp.data.scan.PacketScanner
import com.gardeningapp.data.scan.PacketTextParser
import com.gardeningapp.data.scan.ScannedPacket
import com.gardeningapp.data.scan.SideText
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A thumbnail's longer side, enough for the form's photo strip on a dense screen. */
private const val THUMBNAIL_PIXELS = 240

/**
 * One packet's scan: a photo of each side, read on the phone. Full photos are dropped as soon as they are read.
 * The text and thumbnails stay in memory until [discard], so one side can be retaken. Nothing is stored.
 */
class ScanViewModel(private val reader: PacketReader, private val crops: CropRepository, clock: Clock) : ViewModel() {
    private val years = SeedRepository.MIN_YEAR..(LocalDate.now(clock).year + 1)
    private val state = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = state.asStateFlow()

    /** A side is a new [photo] waiting to be read, or the [text] read from an earlier one. */
    private data class Side(val photo: Bitmap? = null, val text: SideText? = null)

    private val sides = mutableMapOf<PacketSide, Side>()
    private var reading: Job? = null
    private var reads = 0

    /** Opens the camera for a new packet. */
    fun start(isCameraAllowed: Boolean) {
        discard()
        open(PacketSide.Front, isCameraAllowed)
    }

    /** Opens the camera for one side again, keeping what the other side said. */
    fun retake(side: PacketSide, isCameraAllowed: Boolean) {
        reading?.cancel()
        sides.remove(side)
        state.update { it.copy(thumbnails = it.thumbnails.with(side, null)) }
        open(side, isCameraAllowed)
    }

    /** Takes both photos again. A result already on the form stays until the new one is read. */
    fun scanAgain(isCameraAllowed: Boolean) {
        reading?.cancel()
        sides.clear()
        state.update { it.copy(thumbnails = ScanThumbnails()) }
        open(PacketSide.Front, isCameraAllowed)
    }

    /** The gardener answered the permission request, or came back from Settings. */
    fun updatePermission(isCameraAllowed: Boolean) {
        if (isCameraAllowed && state.value.step == ScanStep.NeedsPermission) {
            state.update { it.copy(step = ScanStep.Capturing(missingSide() ?: PacketSide.Front)) }
        }
    }

    fun capture(photo: Bitmap) {
        val side = (state.value.step as? ScanStep.Capturing)?.side ?: return
        sides[side] = Side(photo = photo)
        val next = missingSide()
        state.update {
            it.copy(
                thumbnails = it.thumbnails.with(side, thumbnail(photo)),
                step = if (next == null) ScanStep.Reading else ScanStep.Capturing(next),
            )
        }
        if (next == null) read()
    }

    /** Closes the camera without finishing. An earlier result and its form stay as they were. */
    fun close() {
        reading?.cancel()
        state.update { it.copy(step = ScanStep.Closed, thumbnails = it.result?.thumbnails ?: ScanThumbnails()) }
    }

    /** Forgets the photos, the text and the result. */
    fun discard() {
        reading?.cancel()
        sides.clear()
        state.value = ScanUiState()
    }

    private fun open(side: PacketSide, isCameraAllowed: Boolean) = state.update {
        it.copy(step = if (isCameraAllowed) ScanStep.Capturing(side) else ScanStep.NeedsPermission)
    }

    private fun missingSide(): PacketSide? = PacketSide.entries.firstOrNull { it !in sides }

    private fun read() {
        reading = viewModelScope.launch {
            val scanned = scan()
            if (scanned.isEmpty) {
                state.update { it.copy(step = ScanStep.NothingRead) }
            } else {
                reads++
                state.update {
                    it.copy(step = ScanStep.Closed, result = ScanResult(reads, scanned, it.thumbnails))
                }
            }
        }
    }

    private suspend fun scan(): ScannedPacket = try {
        val parser = PacketTextParser(years, crops.observeCropNames().first(), crops.allVarieties())
        val scanner = PacketScanner(reader, parser)
        val front = textOf(PacketSide.Front, scanner::readFront)
        val back = textOf(PacketSide.Back, scanner::readBack)
        scanner.parse(front, back)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // ML Kit reports failures as plain exceptions, and the gardener's remedy is the same for all of them.
        ScannedPacket()
    }

    private suspend fun textOf(side: PacketSide, read: suspend (Bitmap) -> SideText): SideText {
        val current = requireNotNull(sides[side]) { "No photo of the $side" }
        val text = current.text ?: read(requireNotNull(current.photo) { "The $side was never read" })
        sides[side] = Side(text = text)
        return text
    }

    private fun thumbnail(photo: Bitmap): Bitmap {
        val scale = THUMBNAIL_PIXELS.toFloat() / maxOf(photo.width, photo.height)
        if (scale >= 1f) return photo
        val width = (photo.width * scale).toInt().coerceAtLeast(1)
        val height = (photo.height * scale).toInt().coerceAtLeast(1)
        return photo.scale(width, height)
    }

    private fun ScanThumbnails.with(side: PacketSide, photo: Bitmap?): ScanThumbnails = when (side) {
        PacketSide.Front -> copy(front = photo)
        PacketSide.Back -> copy(back = photo)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val garden = app as GardenApplication
                ScanViewModel(garden.packetReader, garden.repository.crops, Clock.systemDefaultZone())
            }
        }
    }
}
