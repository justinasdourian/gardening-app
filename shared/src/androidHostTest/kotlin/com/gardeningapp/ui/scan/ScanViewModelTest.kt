package com.gardeningapp.ui.scan

import android.graphics.Bitmap
import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.scan.OcrLine
import com.gardeningapp.data.scan.PacketPhoto
import com.gardeningapp.data.scan.PacketReader
import java.io.IOException
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Stand-ins for the two photos, told apart by their width. */
private const val FRONT_WIDTH = 600
private const val BACK_WIDTH = 601

@RunWith(RobolectricTestRunner::class)
class ScanViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = { LocalDate(2026, 6, 1) }

    /** What the fake reader finds on each side, by how far the photo is turned. */
    private var front = mapOf(0 to listOf("Beet", "Golden"))
    private var back = mapOf(0 to listOf("Days to maturity: 60", "Packed for 2027"))
    private var isReaderBroken = false
    private val reads = mutableListOf<Pair<Int, Int>>()

    private lateinit var viewModel: ScanViewModel

    @Before
    fun createViewModel() {
        val reader = PacketReader { photo, degrees ->
            if (isReaderBroken) throw IOException("No model")
            reads += photo.bitmap.width to degrees
            val side = if (photo.bitmap.width == FRONT_WIDTH) front else back
            side[degrees].orEmpty().mapIndexed { index, text -> OcrLine(text, 0, index * 100, 400, index * 100 + 40) }
        }
        viewModel = ScanViewModel(reader, GardenRepository(db, preferences).crops, clock)
        viewModels.put("scan", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private fun photo(width: Int) = PacketPhoto(Bitmap.createBitmap(width, 800, Bitmap.Config.ARGB_8888))

    private fun shootBothSides() {
        viewModel.capture(photo(FRONT_WIDTH))
        viewModel.capture(photo(BACK_WIDTH))
    }

    private suspend fun awaitResult(after: Int = 0): ScanResult = requireNotNull(
        viewModel.uiState.first { (it.result?.id ?: 0) > after }.result,
    )

    @Test
    fun `the camera asks for the front, then the back`() = runTest {
        viewModel.start(isCameraAllowed = true)
        assertEquals(ScanStep.Capturing(PacketSide.Front), viewModel.uiState.value.step)

        viewModel.capture(photo(FRONT_WIDTH))

        assertEquals(ScanStep.Capturing(PacketSide.Back), viewModel.uiState.value.step)
        assertNotNull(viewModel.uiState.value.thumbnails.front)
    }

    @Test
    fun `both sides are read into one result`() = runTest {
        viewModel.start(isCameraAllowed = true)

        shootBothSides()
        val result = awaitResult()

        assertEquals("Beet", result.scanned.crop)
        assertEquals("Golden", result.scanned.variety)
        assertEquals(2027, result.scanned.year)
        assertEquals(ScanStep.Closed, viewModel.uiState.value.step)
    }

    @Test
    fun `a year printed sideways is found by turning the back`() = runTest {
        back = mapOf(0 to listOf("Days to maturity: 60"), 270 to listOf("Packed for 2026"))
        viewModel.start(isCameraAllowed = true)

        shootBothSides()

        assertEquals(2026, awaitResult().scanned.year)
        assertEquals(listOf(0, 90, 270), reads.filter { it.first == BACK_WIDTH }.map { it.second })
    }

    @Test
    fun `retaking the back keeps what the front said`() = runTest {
        viewModel.start(isCameraAllowed = true)
        shootBothSides()
        awaitResult()
        back = mapOf(0 to listOf("Packed for 2025"))
        reads.clear()

        viewModel.retake(PacketSide.Back, isCameraAllowed = true)
        viewModel.capture(photo(BACK_WIDTH))
        val result = awaitResult(after = 1)

        assertEquals("Golden", result.scanned.variety)
        assertEquals(2025, result.scanned.year)
        assertEquals(listOf(BACK_WIDTH), reads.map { it.first })
    }

    @Test
    fun `retaking the front reads only the front again`() = runTest {
        viewModel.start(isCameraAllowed = true)
        shootBothSides()
        awaitResult()
        front = mapOf(0 to listOf("Carrot"))

        viewModel.retake(PacketSide.Front, isCameraAllowed = true)
        viewModel.capture(photo(FRONT_WIDTH))
        val result = awaitResult(after = 1)

        assertEquals("Carrot", result.scanned.crop)
        assertEquals(2027, result.scanned.year)
    }

    @Test
    fun `closing the camera during a retake keeps the earlier result`() = runTest {
        viewModel.start(isCameraAllowed = true)
        shootBothSides()
        val result = awaitResult()

        viewModel.retake(PacketSide.Back, isCameraAllowed = true)
        viewModel.close()

        assertEquals(ScanStep.Closed, viewModel.uiState.value.step)
        assertEquals(result, viewModel.uiState.value.result)
        assertNotNull(viewModel.uiState.value.thumbnails.back)
    }

    @Test
    fun `a declined camera explains itself until it is allowed`() = runTest {
        viewModel.start(isCameraAllowed = false)
        assertEquals(ScanStep.NeedsPermission, viewModel.uiState.value.step)

        viewModel.updatePermission(isCameraAllowed = false)
        assertEquals(ScanStep.NeedsPermission, viewModel.uiState.value.step)
        viewModel.updatePermission(isCameraAllowed = true)

        assertEquals(ScanStep.Capturing(PacketSide.Front), viewModel.uiState.value.step)
    }

    @Test
    fun `nothing readable on either side says so`() = runTest {
        front = emptyMap()
        back = emptyMap()
        viewModel.start(isCameraAllowed = true)

        shootBothSides()

        assertIs<ScanStep.NothingRead>(viewModel.uiState.first { it.step != ScanStep.Reading }.step)
        assertNull(viewModel.uiState.value.result)
    }

    @Test
    fun `a reader that fails says nothing was read`() = runTest {
        isReaderBroken = true
        viewModel.start(isCameraAllowed = true)

        shootBothSides()

        assertIs<ScanStep.NothingRead>(viewModel.uiState.first { it.step != ScanStep.Reading }.step)
    }

    @Test
    fun `discarding forgets the photos and the result`() = runTest {
        viewModel.start(isCameraAllowed = true)
        shootBothSides()
        awaitResult()

        viewModel.discard()

        assertEquals(ScanUiState(), viewModel.uiState.value)
    }
}
