package com.gardeningapp.ui.seeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_form_amount
import com.gardeningapp.shared.resources.packet_form_close
import com.gardeningapp.shared.resources.packet_form_count
import com.gardeningapp.shared.resources.packet_form_count_error
import com.gardeningapp.shared.resources.packet_form_count_helper
import com.gardeningapp.shared.resources.packet_form_count_hint
import com.gardeningapp.shared.resources.packet_form_crop
import com.gardeningapp.shared.resources.packet_form_crop_hint
import com.gardeningapp.shared.resources.packet_form_crop_locked
import com.gardeningapp.shared.resources.packet_form_notes
import com.gardeningapp.shared.resources.packet_form_notes_hint
import com.gardeningapp.shared.resources.packet_form_save_failed
import com.gardeningapp.shared.resources.packet_form_source
import com.gardeningapp.shared.resources.packet_form_source_hint
import com.gardeningapp.shared.resources.packet_form_title_add
import com.gardeningapp.shared.resources.packet_form_title_edit
import com.gardeningapp.shared.resources.packet_form_variety
import com.gardeningapp.shared.resources.packet_form_variety_hint
import com.gardeningapp.shared.resources.packet_form_year
import com.gardeningapp.shared.resources.packet_form_year_error
import com.gardeningapp.shared.resources.packet_form_year_helper
import com.gardeningapp.shared.resources.packet_form_year_hint
import com.gardeningapp.ui.components.CropDropdownField
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.NameField
import com.gardeningapp.ui.components.SeedAmountPicker
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val CloseIcon = strokeIcon("Close", "M6 6l12 12M18 6L6 18")
private val NotesMinHeight = 96.dp

/** The room a field keeps at each side of the label over it. */
private val LabelPadding = 4.dp

/** The full-screen Add or Edit packet form. Everything but the crop is optional. */
@Composable
fun PacketFormScreen(
    state: PacketFormUiState,
    onCropChange: (String) -> Unit,
    onVarietyChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onCountChange: (String) -> Unit,
    onAmountChange: (SeedAmount) -> Unit,
    onSourceChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onGrowingChange: (GrowingField, String) -> Unit,
    onSave: () -> Unit,
    onSaveAndAddAnother: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    toast: String? = null,
    scanHeader: @Composable () -> Unit = {},
    onOpenMatches: () -> Unit = {},
    canAddAnother: Boolean = true,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.safeDrawingPadding()) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = Spacing.Small),
                ) {
                    IconButton(onClick = onClose) {
                        Icon(CloseIcon, contentDescription = stringResource(Res.string.packet_form_close))
                    }
                    Text(
                        text = stringResource(
                            if (state.isEditing) {
                                Res.string.packet_form_title_edit
                            } else {
                                Res.string.packet_form_title_add
                            },
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.Large, vertical = Spacing.ExtraSmall),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Large),
                ) {
                    scanHeader()
                    PacketFields(
                        state,
                        onCropChange,
                        onVarietyChange,
                        onYearChange,
                        onCountChange,
                        onAmountChange,
                        onSourceChange,
                        onNotesChange,
                        onGrowingChange,
                        onOpenMatches,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                PacketFormButtons(
                    state.canSave,
                    onSave,
                    onSaveAndAddAnother.takeUnless { state.isEditing || !canAddAnother },
                    isScanned = state.scanReport != null,
                )
            }
            if (toast != null) {
                SeedsToast(toast, Modifier.align(Alignment.BottomCenter).padding(bottom = SeedsToastBottom))
            }
        }
    }
}

@Composable
private fun PacketFields(
    state: PacketFormUiState,
    onCropChange: (String) -> Unit,
    onVarietyChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onCountChange: (String) -> Unit,
    onAmountChange: (SeedAmount) -> Unit,
    onSourceChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onGrowingChange: (GrowingField, String) -> Unit,
    onOpenMatches: () -> Unit,
) {
    val numbers = KeyboardOptions(keyboardType = KeyboardType.Number)
    val cropFocus = remember { FocusRequester() }
    LaunchedEffect(state.cropFocusTick) { if (state.cropFocusTick > 0) cropFocus.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        if (state.isCropLocked) {
            LabeledTextField(
                value = state.cropName,
                onValueChange = {},
                label = stringResource(Res.string.packet_form_crop),
                hint = stringResource(Res.string.packet_form_crop_locked),
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            CropDropdownField(
                value = state.cropName,
                onValueChange = onCropChange,
                label = stringResource(Res.string.packet_form_crop),
                placeholder = stringResource(Res.string.packet_form_crop_hint),
                suggestions = state.cropSuggestions,
                fieldModifier = Modifier.focusRequester(cropFocus),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            NameField(
                value = state.variety,
                onValueChange = onVarietyChange,
                label = stringResource(Res.string.packet_form_variety),
                placeholder = stringResource(Res.string.packet_form_variety_hint),
                suggestions = state.varietySuggestions,
                imeAction = ImeAction.Next,
                trailingIcon = addedTag(state.variety, state.added?.variety),
            )
            DuplicateHint(state.matches, onOpenMatches)
        }
        YearAndCount(state, onYearChange, onCountChange, numbers)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            Text(
                text = stringResource(Res.string.packet_form_amount),
                modifier = Modifier.padding(start = Spacing.ExtraSmall),
                style = MaterialTheme.typography.labelMedium,
            )
            SeedAmountPicker(selected = state.amount, onSelect = onAmountChange)
        }
        LabeledTextField(
            value = state.source,
            onValueChange = onSourceChange,
            label = stringResource(Res.string.packet_form_source),
            placeholder = stringResource(Res.string.packet_form_source_hint),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            trailingIcon = addedTag(state.source, state.added?.source),
            modifier = Modifier.fillMaxWidth(),
        )
        GrowingInfoFields(
            state.growing,
            state.isMaturityInvalid,
            state.isEmergeInvalid,
            onGrowingChange,
            added = state.added?.growing,
        )
        LabeledTextField(
            value = state.notes,
            onValueChange = onNotesChange,
            label = stringResource(Res.string.packet_form_notes),
            placeholder = stringResource(Res.string.packet_form_notes_hint),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
            trailingIcon = addedTag(state.notes, state.added?.notes),
            modifier = Modifier.fillMaxWidth().heightIn(min = NotesMinHeight),
        )
        if (state.isSaveFailed) {
            Text(
                text = stringResource(Res.string.packet_form_save_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** From this font scale up the two fields stack, so their labels and hints never wrap into each other. */
private const val STACK_FROM_FONT_SCALE = 1.5f

@Composable
private fun YearAndCount(
    state: PacketFormUiState,
    onYearChange: (String) -> Unit,
    onCountChange: (String) -> Unit,
    numbers: KeyboardOptions,
) {
    val isLargeText = LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE
    val countLabel = stringResource(Res.string.packet_form_count)
    val labelStyle = MaterialTheme.typography.labelMedium
    val textMeasurer = rememberTextMeasurer()
    val year: @Composable (Modifier) -> Unit = { modifier ->
        LabeledTextField(
            value = state.yearText,
            onValueChange = onYearChange,
            label = stringResource(Res.string.packet_form_year),
            placeholder = stringResource(Res.string.packet_form_year_hint),
            hint = if (state.isYearInvalid) {
                stringResource(Res.string.packet_form_year_error, state.yearRange.first, state.yearRange.last)
            } else {
                stringResource(Res.string.packet_form_year_helper)
            },
            isError = state.isYearInvalid,
            trailingIcon = addedTag(state.yearText, state.added?.yearText),
            keyboardOptions = numbers,
            modifier = modifier,
        )
    }
    val count: @Composable (Modifier) -> Unit = { modifier ->
        LabeledTextField(
            value = state.countText,
            onValueChange = onCountChange,
            label = countLabel,
            placeholder = stringResource(Res.string.packet_form_count_hint),
            hint = if (state.isCountInvalid) {
                val max = SeedRepository.SEED_COUNT_RANGE.last.toWholeNumber()
                stringResource(Res.string.packet_form_count_error, max)
            } else {
                stringResource(Res.string.packet_form_count_helper)
            },
            isError = state.isCountInvalid,
            trailingIcon = addedTag(state.countText, state.added?.countText),
            keyboardOptions = numbers,
            modifier = modifier,
        )
    }
    // Laid out without BoxWithConstraints: inside its subcomposition, a phone's fields kept a stale text size.
    val labelWidth = textMeasurer.measure(countLabel, labelStyle).size.width
    Layout(
        content = {
            year(Modifier.fillMaxWidth())
            count(Modifier.fillMaxWidth())
        },
    ) { measurables, constraints ->
        val gap = Spacing.Medium.roundToPx()
        val half = (constraints.maxWidth - gap) / 2
        // A label that wraps would push its box below the other's, so then they stack too.
        val isStacked = isLargeText || labelWidth + LabelPadding.roundToPx() * 2 > half
        val width = if (isStacked) constraints.maxWidth else half
        val fields = measurables.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }
        val between = Spacing.Large.roundToPx()
        val height = if (isStacked) fields.sumOf { it.height } + between else fields.maxOf { it.height }
        layout(constraints.maxWidth, height) {
            var x = 0
            var y = 0
            fields.forEach {
                it.placeRelative(x, y)
                if (isStacked) y += it.height + between else x += it.width + gap
            }
        }
    }
}

@Preview
@Composable
private fun PacketFormScreenPreview() {
    GardenTheme {
        PacketFormScreen(
            state = PacketFormUiState(
                cropName = "Tomato",
                variety = "Sungold",
                yearText = "2025",
                yearRange =
                    1900..2027,
            ),
            onCropChange = {}, onVarietyChange = {}, onYearChange = {}, onCountChange = {}, onAmountChange = {},
            onSourceChange = {}, onNotesChange = {}, onGrowingChange = { _, _ -> }, onSave = {},
            onSaveAndAddAnother = {}, onClose = {},
        )
    }
}
