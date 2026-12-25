package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.CropRepository
import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.PacketCropLockedException
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.scan.ScannedPacket
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** The Add packet form, or with a [packetId] the Edit packet form for that packet. */
class PacketFormViewModel(
    private val seeds: SeedRepository,
    private val crops: CropRepository,
    currentDate: () -> LocalDate,
    packetId: Long? = null,
) : ViewModel() {
    private val today = currentDate()
    private val yearRange = SeedRepository.MIN_YEAR..(today.year + 1)
    private val state = MutableStateFlow(PacketFormUiState(isEditing = packetId != null, yearRange = yearRange))
    val uiState: StateFlow<PacketFormUiState> = state.asStateFlow()

    /** What the form held when the gardener last started on it, so closing an untouched form asks nothing. */
    private var untouched = state.value.fields()
    private var suggestionJob: Job? = null

    /** Every crop, read once for this form. */
    private var allCrops: List<CropSuggestion>? = null

    /** What the last scan found, and which scan it was. */
    private var scanned: PacketFormFields? = null
    private var appliedScanId: Int? = null

    /** What Scan to fill has put in an edited packet's blank fields, so far. */
    private var added: PacketFormFields? = null

    /** The packet being edited, once read. */
    private var original: SeedPacket? = null

    init {
        // A new packet offers every crop as soon as its Crop field has focus.
        if (packetId != null) loadPacket(packetId) else loadSuggestions()
        watchMatches(packetId)
    }

    /** Keeps the "you already have this" matches in step with the crop and variety as they change. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun watchMatches(exceptPacketId: Long?) {
        viewModelScope.launch {
            state.map { it.cropName to it.variety }
                .distinctUntilChanged()
                .flatMapLatest { (crop, variety) ->
                    if (crop.isBlank()) {
                        flowOf(
                            emptyList(),
                        )
                    } else {
                        seeds.observeMatchingPackets(crop, variety, exceptPacketId)
                    }
                }
                .collect { matches -> state.update { it.copy(matches = matches) } }
        }
    }

    private fun loadPacket(id: Long) {
        viewModelScope.launch {
            val details = seeds.observePacketDetails(id).first() ?: return@launch
            val packet = details.packet
            original = packet
            state.update {
                val loaded = it.copy(
                    cropName = packet.cropName,
                    variety = packet.variety.orEmpty(),
                    yearText = packet.year?.toString().orEmpty(),
                    countText = packet.seedCount?.toString().orEmpty(),
                    amount = packet.amount,
                    source = packet.source.orEmpty(),
                    notes = packet.notes.orEmpty(),
                    growing = packet.growing.toText(),
                    isCropLocked = details.plantedFrom.isNotEmpty(),
                )
                // Set before the new state is published, so a collector that reacts at once sees no unsaved input.
                untouched = loaded.fields()
                loaded
            }
        }
    }

    /** Starts the form with a crop typed in, unless the gardener has already typed one. */
    fun prefillCrop(name: String) {
        if (state.value.cropName.isNotEmpty()) return
        state.update { it.copy(cropName = name) }
        untouched = state.value.fields()
        loadSuggestions()
    }

    /**
     * Fills the form from a scan, once per [scanId]. A field takes the scanned value when it is blank or still
     * holds what an earlier scan put there, so scanning again keeps the gardener's edits. With [onlyBlank], as
     * in Edit packet's Scan to fill, a value the packet already had is never replaced, and the filled fields
     * are tagged as added.
     */
    fun applyScan(packet: ScannedPacket, scanId: Int, onlyBlank: Boolean = false) {
        if (scanId == appliedScanId) return
        if (onlyBlank && original == null) return
        appliedScanId = scanId
        val wasUntouched = !hasUnsavedInput
        val found = packet.toFields()
        val before = state.value.fields()
        val earlier = if (onlyBlank) added else scanned
        val filled = before.filledFrom(found, earlier)
        scanned = found
        if (onlyBlank) added = filled.addedSince(before, earlier)
        state.update {
            it.copy(
                cropName = filled.cropName,
                variety = filled.variety,
                yearText = filled.yearText,
                countText = filled.countText,
                source = filled.source,
                notes = filled.notes,
                growing = filled.growing,
                isYearInvalid = false,
                isCountInvalid = false,
                isMaturityInvalid = false,
                isEmergeInvalid = false,
                cropSuggestions = emptyList(),
                varietySuggestions = emptyList(),
                scanReport = if (onlyBlank) null else filled.report(),
                added = added,
                cropFocusTick = if (filled.cropName.isBlank()) it.cropFocusTick + 1 else it.cropFocusTick,
            )
        }
        if (wasUntouched && !onlyBlank) untouched = state.value.fields()
        // With no crop read, the field takes focus next, so it needs its list.
        if (filled.cropName.isBlank()) loadSuggestions()
    }

    fun updateCrop(text: String) {
        state.update { it.copy(cropName = text) }
        loadSuggestions()
    }

    fun updateVariety(text: String) {
        state.update { it.copy(variety = text) }
        loadSuggestions()
    }

    fun updateYear(text: String) = state.update {
        it.copy(yearText = digits(text, MAX_YEAR_DIGITS), isYearInvalid = false)
    }

    fun updateCount(text: String) =
        state.update { it.copy(countText = digits(text, MAX_COUNT_DIGITS), isCountInvalid = false) }

    fun updateAmount(amount: SeedAmount) = state.update { it.copy(amount = amount) }

    fun updateSource(text: String) = state.update { it.copy(source = text) }

    fun updateNotes(text: String) = state.update { it.copy(notes = text) }

    fun updateGrowing(field: GrowingField, text: String) = state.update {
        val kept = when (field) {
            GrowingField.DaysToMaturity, GrowingField.DaysToEmerge ->
                text.filter { char -> char.isDigit() || char in DAY_RANGE_MARKS }.take(MAX_DAYS_LENGTH)

            GrowingField.PlantingDepth, GrowingField.Spacing -> text.take(SeedRepository.MAX_GROWING_TEXT_LENGTH)
        }
        it.copy(
            growing = it.growing.with(field, kept),
            isMaturityInvalid = it.isMaturityInvalid && field != GrowingField.DaysToMaturity,
            isEmergeInvalid = it.isEmergeInvalid && field != GrowingField.DaysToEmerge,
        )
    }

    /** Saves the packet and calls [onSaved] with what was saved. A bad number is flagged instead. */
    fun save(onSaved: (SavedPacket) -> Unit) = saveForm(onSaved)

    /**
     * Saves the packet, then clears the form for the next one but keeps the year and source, since packets
     * bought together usually share them. Calls [onSaved] with what was saved.
     */
    fun saveAndAddAnother(onSaved: (SavedPacket) -> Unit) = saveForm { saved ->
        state.update {
            PacketFormUiState(
                yearText = it.yearText,
                source = it.source,
                yearRange = yearRange,
                cropFocusTick = it.cropFocusTick + 1,
            )
        }
        untouched = state.value.fields()
        // The packet just saved changes what is on hand.
        allCrops = null
        loadSuggestions()
        onSaved(saved.copy(isAddingAnother = true))
    }

    private fun saveForm(onSaved: (SavedPacket) -> Unit) {
        val draft = validDraft() ?: return
        state.update { it.copy(isSaving = true, isSaveFailed = false) }
        viewModelScope.launch {
            val packet = original
            if (packet != null) {
                saveEdit(packet, draft, onSaved)
                return@launch
            }
            try {
                val id = seeds.addPacket(draft)
                state.update { it.copy(isSaving = false) }
                onSaved(SavedPacket(CropNames.cleanVariety(draft.variety) ?: draft.cropName, draft.year, id))
            } catch (_: IllegalArgumentException) {
                state.update { it.copy(isSaving = false, isSaveFailed = true) }
            }
        }
    }

    /** The form as a draft, or null when a year, count or day field is out of range, which it flags. */
    private fun validDraft(): PacketDraft? {
        val form = state.value
        if (!form.canSave) return null
        val year = form.yearText.toIntOrNull()
        val count = form.countText.toIntOrNull()
        val isYearInvalid = form.yearText.isNotEmpty() && year !in yearRange
        val isCountInvalid = form.countText.isNotEmpty() && count !in SeedRepository.SEED_COUNT_RANGE
        val isMaturityInvalid = isBadDays(form.growing.daysToMaturity)
        val isEmergeInvalid = isBadDays(form.growing.daysToEmerge)
        if (isYearInvalid || isCountInvalid || isMaturityInvalid || isEmergeInvalid) {
            state.update {
                it.copy(
                    isYearInvalid = isYearInvalid,
                    isCountInvalid = isCountInvalid,
                    isMaturityInvalid = isMaturityInvalid,
                    isEmergeInvalid = isEmergeInvalid,
                )
            }
            return null
        }
        val crop = CropNames.clean(form.cropName).replaceFirstChar { it.uppercase() }
        val growing = form.growing.toGrowingInfo()
        return PacketDraft(crop, form.variety, year, form.amount, count, form.source, form.notes, growing)
    }

    /**
     * Saves edits, asking first whether a changed variety should change everywhere only when that matters: the
     * crop is unchanged, the old variety is used elsewhere, and the new one isn't a variety the crop already has
     * (that just moves this packet). A change of spelling alone renames everywhere without asking.
     */
    private suspend fun saveEdit(packet: SeedPacket, draft: PacketDraft, onSaved: (SavedPacket) -> Unit) {
        val old = packet.variety
        val new = CropNames.cleanVariety(draft.variety)
        val isSameCrop = CropNames.key(draft.cropName) == CropNames.key(packet.cropName)
        if (!isSameCrop || old == null || new == null || new == old) return persistEdit(packet, draft, false, onSaved)
        if (CropNames.key(new) == CropNames.key(old)) return persistEdit(packet, draft, true, onSaved)
        val usage = seeds.varietyUsage(packet.cropId, old, exceptPacketId = packet.id)
        val isNewTaken = !seeds.varietyUsage(packet.cropId, new, exceptPacketId = packet.id).isUnused
        if (usage.isUnused || isNewTaken) return persistEdit(packet, draft, false, onSaved)
        state.update {
            it.copy(isSaving = false, scopePrompt = VarietyScopePrompt(old, new, usage.packets, usage.plantings))
        }
    }

    /** Answers the "everywhere, or just this packet?" question and saves. */
    fun chooseScope(isEverywhere: Boolean, onSaved: (SavedPacket) -> Unit) {
        val packet = original ?: return
        val draft = validDraft() ?: return
        state.update { it.copy(scopePrompt = null, isSaving = true) }
        viewModelScope.launch { persistEdit(packet, draft, isEverywhere, onSaved) }
    }

    /** Closes the question without saving, leaving the form as it is. */
    fun dismissScope() = state.update { it.copy(scopePrompt = null) }

    private suspend fun persistEdit(
        packet: SeedPacket,
        draft: PacketDraft,
        isEverywhere: Boolean,
        onSaved: (SavedPacket) -> Unit,
    ) {
        try {
            seeds.updatePacket(packet.id, draft, renameVarietyEverywhere = isEverywhere)
            state.update { it.copy(isSaving = false) }
            val name = CropNames.cleanVariety(draft.variety) ?: draft.cropName
            val isRenamed = isEverywhere && CropNames.key(name) != CropNames.key(packet.variety.orEmpty())
            onSaved(SavedPacket(name, draft.year, isEdit = true, isRenamedEverywhere = isRenamed))
        } catch (_: PacketCropLockedException) {
            state.update { it.copy(isSaving = false, isCropLocked = true, cropName = packet.cropName) }
        } catch (_: IllegalArgumentException) {
            state.update { it.copy(isSaving = false, isSaveFailed = true) }
        }
    }

    /** Whether closing would lose something the gardener typed or changed. */
    val hasUnsavedInput: Boolean get() = state.value.fields() != untouched

    /** Replaces in-flight lookups, so suggestions always match the latest text. */
    private fun loadSuggestions() {
        suggestionJob?.cancel()
        suggestionJob = viewModelScope.launch {
            val form = state.value
            val all = allCrops ?: crops.allCrops().also { allCrops = it }
            val cropSuggestions = all.filter {
                CropNames.matchesWordStart(it.name, form.cropName) &&
                    !it.name.equals(form.cropName.trim(), ignoreCase = true)
            }
            val varietySuggestions = if (form.cropName.isBlank()) {
                emptyList()
            } else {
                crops.suggestVarieties(form.cropName, form.variety)
                    .filterNot { it.equals(form.variety.trim(), ignoreCase = true) }
            }
            state.update {
                it.copy(
                    cropSuggestions = cropSuggestions,
                    varietySuggestions = varietySuggestions.take(MAX_SUGGESTIONS),
                )
            }
        }
    }

    private fun isBadDays(text: String): Boolean = text.isNotBlank() && DayRange.parse(text) == null

    private fun digits(text: String, max: Int): String = text.filter(Char::isDigit).take(max)

    companion object {
        private const val MAX_YEAR_DIGITS = 4
        private const val MAX_COUNT_DIGITS = 6

        /** Room for "365 - 365". */
        private const val MAX_DAYS_LENGTH = 9
        private const val DAY_RANGE_MARKS = "-– "

        /** Variety chips shown under the field. More would push the form off screen. */
        const val MAX_SUGGESTIONS = 5

        /** A factory for the Add form, or the Edit form when [packetId] is given. */
        fun factory(packetId: Long? = null): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val garden = app as GardenApplication
                PacketFormViewModel(garden.container.seeds, garden.container.repository.crops, ::currentDate, packetId)
            }
        }
    }
}
