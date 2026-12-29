package com.gardeningapp.ui.planting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.LastTime
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.plusDays
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.date_range
import com.gardeningapp.shared.resources.date_range_same_month
import com.gardeningapp.shared.resources.details_cancel_plan
import com.gardeningapp.shared.resources.details_clear
import com.gardeningapp.shared.resources.details_depth
import com.gardeningapp.shared.resources.details_edit
import com.gardeningapp.shared.resources.details_no_variety
import com.gardeningapp.shared.resources.details_planned_for
import com.gardeningapp.shared.resources.details_planned_sow
import com.gardeningapp.shared.resources.details_planted_on
import com.gardeningapp.shared.resources.details_sown_on
import com.gardeningapp.shared.resources.details_spacing
import com.gardeningapp.shared.resources.history_growing
import com.gardeningapp.shared.resources.plant_count
import com.gardeningapp.shared.resources.tray_harvesting_since
import com.gardeningapp.shared.resources.tray_packet_line
import com.gardeningapp.shared.resources.tray_packet_line_no_source
import com.gardeningapp.shared.resources.tray_sprout_line
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.HarvestBasket
import com.gardeningapp.ui.components.Tag
import com.gardeningapp.ui.components.TagKind
import com.gardeningapp.ui.components.outdentTextButton
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.components.tidyMeasurement
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.harvests.HarvestCallbacks
import com.gardeningapp.ui.harvests.HarvestSection
import com.gardeningapp.ui.reminders.ReminderCallbacks
import com.gardeningapp.ui.reminders.ReminderList
import com.gardeningapp.ui.reminders.ReminderRow
import com.gardeningapp.ui.reminders.isHarvestNear
import com.gardeningapp.ui.reminders.shortDate
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CropIconSize = 64.dp

/**
 * What is in a planting and what it reminds her of, with Edit and Clear. [packet] is the one it was planted from,
 * if any.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingDetailsSheet(
    planting: Planting,
    bedName: String,
    packet: SeedPacket?,
    reminders: List<ReminderRow>,
    today: LocalDate,
    onEditClick: () -> Unit,
    onClearClick: () -> Unit,
    onNotesClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** For the sheet's content, to hear touches on it. */
    contentModifier: Modifier = Modifier,
    lastTimes: Map<ReminderType, LastTime> = emptyMap(),
    reminderCallbacks: ReminderCallbacks = ReminderCallbacks.None,
    message: @Composable () -> Unit = {},
    harvests: List<Harvest> = emptyList(),
    harvestCallbacks: HarvestCallbacks = HarvestCallbacks.None,
    /** Drawn over the content and under the message, sized to the sheet. */
    animation: @Composable BoxScope.() -> Unit = {},
    /** Suggest timing and what goes with it, under the reminders. */
    suggestion: @Composable () -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // A tall sheet stops below the status bar, whose icons are white.
        modifier = modifier.statusBarsPadding(),
        // Fully expanded only: a half-open sheet would hide Clear and Edit.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        properties = GardenSheetProperties,
    ) {
        Box(contentModifier) {
            val content = DetailsContent(planting, bedName, packet, reminders, lastTimes, today, harvests)
            var messageHeight by remember { mutableIntStateOf(0) }
            // The message gets its own room under the content, so it covers no button.
            Box(Modifier.padding(bottom = with(LocalDensity.current) { messageHeight.toDp() })) {
                PlantingDetails(
                    content,
                    reminderCallbacks,
                    onEditClick,
                    onClearClick,
                    onNotesClick,
                    harvestCallbacks,
                    suggestion,
                )
            }
            animation()
            Box(Modifier.align(Alignment.BottomCenter).onSizeChanged { messageHeight = it.height }) { message() }
        }
    }
}

/** What the details sheet says about one planting. */
private data class DetailsContent(
    val planting: Planting,
    val bedName: String,
    val packet: SeedPacket?,
    val reminders: List<ReminderRow>,
    val lastTimes: Map<ReminderType, LastTime>,
    val today: LocalDate,
    val harvests: List<Harvest> = emptyList(),
)

@Composable
private fun PlantingDetails(
    content: DetailsContent,
    reminderCallbacks: ReminderCallbacks,
    onEditClick: () -> Unit,
    onClearClick: () -> Unit,
    onNotesClick: () -> Unit,
    harvestCallbacks: HarvestCallbacks = HarvestCallbacks.None,
    suggestion: @Composable () -> Unit = {},
) {
    val (planting, bedName, packet, reminders, lastTimes, today, harvests) = content
    val isPlanned = planting.isPlanned
    Column(
        // Large text can make the sheet taller than the screen, and Clear and Edit sit at the bottom.
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.ExtraLarge, end = Spacing.ExtraLarge, bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
        ) {
            CropIcon(planting.cropName, planting.variety, isPlanned, CropIconSize)
            Column {
                Text(planting.cropName, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = planting.variety ?: stringResource(Res.string.details_no_variety),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        PlantingTags(planting, today, reminderCallbacks.onHarvestStartClick)
        PlantingSource(planting, bedName, packet, today)
        if (isHarvestNear(planting, reminders, today)) {
            HarvestSection(
                plantingId = planting.id,
                harvests = harvests,
                today = today,
                onLog = { harvestCallbacks.onLog(planting.id) },
                onEdit = harvestCallbacks.onEdit,
            )
        }
        ReminderList(planting, reminders, lastTimes, today, reminderCallbacks, suggestion = suggestion)
        packet?.let { GrowingFacts(it) }
        NotesCard(notes = planting.notes, onClick = onNotesClick)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onClearClick, modifier = Modifier.outdentTextButton()) {
                Text(
                    text = stringResource(if (isPlanned) Res.string.details_cancel_plan else Res.string.details_clear),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(onClick = onEditClick) { Text(stringResource(Res.string.details_edit)) }
        }
    }
}

/** When it went in or was sown, or will be, and how many plants. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlantingTags(planting: Planting, today: LocalDate, onHarvestClick: (plantingId: Long) -> Unit) {
    val isPlanned = planting.isPlanned
    val date = planting.plantedDate.toDisplayString()
    val kind = if (isPlanned) TagKind.Plan else TagKind.Fact
    val dateText = when {
        planting.sowing == Sowing.Sown && isPlanned -> Res.string.details_planned_sow
        planting.sowing == Sowing.Sown -> Res.string.details_sown_on
        isPlanned -> Res.string.details_planned_for
        else -> Res.string.details_planted_on
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        StateTag(planting, today, onHarvestClick)
        Tag(stringResource(dateText, date), kind)
        Tag(relativeDay(planting.plantedDate, today), kind)
        if (planting.sowing == Sowing.Planted) {
            planting.plantCount?.let {
                Tag(pluralStringResource(Res.plurals.plant_count, it, it.toWholeNumber()), TagKind.Fact)
            }
        }
    }
}

/**
 * Growing or being picked. A planned planting has none, since its date tag already says so. Tapping "Harvesting since"
 * corrects the day when she started the harvest herself.
 */
@Composable
private fun StateTag(planting: Planting, today: LocalDate, onHarvestClick: (plantingId: Long) -> Unit) {
    val started = planting.harvestStartedDate
    when {
        planting.isPlanned -> Unit

        started != null -> Tag(
            text = stringResource(Res.string.tray_harvesting_since, shortDate(started, today)),
            kind = TagKind.Growing,
            // Only her own start day can be corrected here. A logged harvest is edited instead.
            modifier = if (planting.ownHarvestStartDate == started) {
                Modifier.clickable(role = Role.Button) { onHarvestClick(planting.id) }
            } else {
                Modifier
            },
            leading = { HarvestBasket() },
        )

        else -> Tag(stringResource(Res.string.history_growing), TagKind.Growing)
    }
}

/** The bed and the packet it came from, then when a sown crop may come up. */
@Composable
private fun PlantingSource(planting: Planting, bedName: String, packet: SeedPacket?, today: LocalDate) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
        val source = packet?.source
        Text(
            text = when {
                packet == null -> bedName
                source == null -> stringResource(Res.string.tray_packet_line_no_source, bedName)
                else -> stringResource(Res.string.tray_packet_line, bedName, source)
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        sproutDates(planting, packet, today)?.let {
            Text(
                text = stringResource(Res.string.tray_sprout_line, it),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Jul 8–10" until those days have passed, for a crop sown from a packet that says. */
@Composable
private fun sproutDates(planting: Planting, packet: SeedPacket?, today: LocalDate): String? {
    val days = packet?.growing?.daysToEmerge ?: return null
    if (planting.sowing != Sowing.Sown || planting.isPlanned) return null
    val first = planting.plantedDate.plusDays(days.min)
    val last = planting.plantedDate.plusDays(days.max)
    if (today > last) return null
    return when {
        first == last -> shortDate(first, today)

        first.yearMonth == last.yearMonth ->
            stringResource(Res.string.date_range_same_month, shortDate(first, today), last.day.toString())

        else -> stringResource(Res.string.date_range, shortDate(first, today), shortDate(last, today))
    }
}

/** The packet's spacing and depth, on one line. */
@Composable
private fun GrowingFacts(packet: SeedPacket) {
    val facts = listOfNotNull(
        packet.growing.spacing?.let { stringResource(Res.string.details_spacing, tidyMeasurement(it)) },
        packet.growing.plantingDepth?.let { stringResource(Res.string.details_depth, tidyMeasurement(it)) },
    )
    if (facts.isNotEmpty()) Text(facts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
}

@Preview
@Composable
private fun PlantingDetailsPreview() {
    GardenTheme {
        PlantingDetails(
            content = DetailsContent(
                planting = PlantingPreviewData.garlic,
                bedName = "Bed 2",
                packet = PlantingPreviewData.garlicPacket,
                reminders = emptyList(),
                lastTimes = emptyMap(),
                today = PlantingPreviewData.today,
            ),
            reminderCallbacks = ReminderCallbacks.None,
            onEditClick = {},
            onClearClick = {},
            onNotesClick = {},
        )
    }
}

@Preview
@Composable
private fun PlannedPlantingDetailsPreview() {
    GardenTheme {
        PlantingDetails(
            content = DetailsContent(
                planting = PlantingPreviewData.peas,
                bedName = "Bed 2",
                packet = null,
                reminders = emptyList(),
                lastTimes = emptyMap(),
                today = PlantingPreviewData.today,
            ),
            reminderCallbacks = ReminderCallbacks.None,
            onEditClick = {},
            onClearClick = {},
            onNotesClick = {},
        )
    }
}
