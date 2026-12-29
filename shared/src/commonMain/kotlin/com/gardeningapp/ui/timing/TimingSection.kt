package com.gardeningapp.ui.timing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Planting
import com.gardeningapp.data.timing.SuggestionError
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_suggestion_offer_add
import com.gardeningapp.shared.resources.reminder_type_fertilize
import com.gardeningapp.shared.resources.settings_line_then
import com.gardeningapp.shared.resources.suggestion_ask
import com.gardeningapp.shared.resources.suggestion_error_crop
import com.gardeningapp.shared.resources.suggestion_error_limit
import com.gardeningapp.shared.resources.suggestion_error_offline
import com.gardeningapp.shared.resources.suggestion_error_unavailable
import com.gardeningapp.shared.resources.suggestion_loading
import com.gardeningapp.shared.resources.suggestion_offer_add
import com.gardeningapp.ui.components.MainOutlinedButton
import com.gardeningapp.ui.reminders.ReminderRow
import com.gardeningapp.ui.reminders.everyInline
import com.gardeningapp.ui.reminders.rowWhen
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import com.gardeningapp.ui.yard.YardIcons
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val SpinnerSize = 20.dp
private val SpinnerWidth = 2.dp
private val LoadingHeight = 48.dp

/**
 * Under a planting's reminders: the Fertilize offer, why a suggestion failed, and Suggest timing or that it is on its
 * way.
 */
@Composable
fun TimingSection(
    planting: Planting,
    offer: ReminderRow?,
    timing: TimingState,
    today: LocalDate,
    callbacks: TimingCallbacks,
    modifier: Modifier = Modifier,
) {
    val isLoading = isLoadingTiming(planting, timing)
    val error = suggestionError(planting, timing)
    val canAsk = canSuggest(planting, timing) && !isLoading && !isFinalError(error)
    if (offer == null && !isLoading && error == null && !canAsk) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        offer?.let { Offer(planting, it, today) { callbacks.onAddFertilize(planting.id) } }
        error?.let { ErrorNotice(it, planting.cropName) }
        if (isLoading) Loading()
        if (canAsk) {
            MainOutlinedButton(onClick = { callbacks.onAsk(planting.id) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.suggestion_ask))
            }
        }
    }
}

@Composable
private fun Offer(planting: Planting, row: ReminderRow, today: LocalDate, onAdd: () -> Unit) {
    val first = rowWhen(row, planting, today)
    val every = row.reminder.everyDays
    val timingText = every?.let { stringResource(Res.string.settings_line_then, first, everyInline(it)) } ?: first
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.reminder_type_fertilize), style = MaterialTheme.typography.titleMedium)
            Text(
                text = timingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val label = stringResource(Res.string.a11y_suggestion_offer_add)
        MainOutlinedButton(onClick = onAdd, modifier = Modifier.semantics { contentDescription = label }) {
            Text(stringResource(Res.string.suggestion_offer_add))
        }
    }
}

@Composable
private fun ErrorNotice(error: SuggestionError, cropName: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = GardenTheme.colors.noticeContainer,
        contentColor = GardenTheme.colors.noticeContent,
    ) {
        val text = when (error) {
            SuggestionError.Offline -> stringResource(Res.string.suggestion_error_offline)
            SuggestionError.Unavailable -> stringResource(Res.string.suggestion_error_unavailable)
            SuggestionError.DailyLimit -> stringResource(Res.string.suggestion_error_limit)
            SuggestionError.NotACrop -> stringResource(Res.string.suggestion_error_crop, cropName)
        }
        Row(Modifier.padding(Spacing.Medium), horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
            Icon(YardIcons.Notice, contentDescription = null, tint = GardenTheme.colors.noticeIcon)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Loading() {
    Surface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.heightIn(
                min = LoadingHeight,
            ).padding(horizontal = Spacing.Large, vertical = Spacing.Small),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(SpinnerSize), strokeWidth = SpinnerWidth)
            Text(
                text = stringResource(Res.string.suggestion_loading),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
