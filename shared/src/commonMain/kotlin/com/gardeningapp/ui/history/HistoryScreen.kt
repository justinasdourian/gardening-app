package com.gardeningapp.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.history_empty_body
import com.gardeningapp.shared.resources.history_empty_garden
import com.gardeningapp.shared.resources.history_empty_title
import com.gardeningapp.shared.resources.history_no_match_body
import com.gardeningapp.shared.resources.history_no_match_garden
import com.gardeningapp.shared.resources.history_no_match_title
import com.gardeningapp.shared.resources.history_search
import com.gardeningapp.shared.resources.tab_history
import com.gardeningapp.ui.components.EmptyGarden
import com.gardeningapp.ui.components.GardenFilter
import com.gardeningapp.ui.components.HeirloomMark
import com.gardeningapp.ui.components.SearchField
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val YearRuleThickness = 2.dp
private val MessageMargin = 32.dp

/** Every planting that has gone in the ground, newest first, with search above the list. */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onQueryChange: (String) -> Unit,
    onItemClick: (plantingId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onFilter: (gardenId: Long?) -> Unit = {},
) {
    // The details would otherwise open under the search field's keyboard.
    val focusManager = LocalFocusManager.current
    val openItem = { plantingId: Long ->
        focusManager.clearFocus()
        onItemClick(plantingId)
    }
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.Large, vertical = Spacing.Medium),
                verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
            ) {
                Text(
                    text = stringResource(Res.string.tab_history),
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(horizontal = Spacing.ExtraSmall),
                )
                if (state.hasHistory) SearchField(state.query, onQueryChange, stringResource(Res.string.history_search))
                if (state.hasHistory && state.gardens.size > 1) {
                    GardenFilter(state.gardens, state.gardenFilter, onFilter)
                }
            }
            when {
                !state.isLoaded -> Unit
                !state.hasHistory -> NothingGrown()
                state.years.isEmpty() -> NothingShown(state) { onFilter(null) }
                else -> HistoryYears(state.years, openItem)
            }
        }
    }
}

@Composable
private fun HistoryYears(years: List<HistoryYear>, onItemClick: (Long) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        years.forEach { year ->
            item(key = "year-${year.year}") { YearHeading(year.year) }
            items(year.items, key = { it.plantingId }) { HistoryItemRow(it, onClick = { onItemClick(it.plantingId) }) }
        }
    }
}

@Composable
private fun YearHeading(year: Int) {
    Row(
        modifier = Modifier.padding(start = Spacing.Large, top = Spacing.Large, end = Spacing.Large),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GardenTheme.colors.roma,
        )
        HorizontalDivider(thickness = YearRuleThickness)
    }
}

@Composable
private fun ColumnScope.NothingGrown() {
    CenteredMessage(
        title = stringResource(Res.string.history_empty_title),
        body = stringResource(Res.string.history_empty_body),
        modifier = Modifier.weight(1f),
    ) {
        HeirloomMark()
    }
}

/** The search matched nothing, or the garden picked has nothing in History. */
@Composable
private fun NothingShown(state: HistoryUiState, onShowAll: () -> Unit) {
    val garden = state.filteredGarden
    val query = state.query.trim()
    when {
        garden == null -> NoMatch(query)
        query.isEmpty() -> EmptyGarden(stringResource(Res.string.history_empty_garden, garden.name), onShowAll)
        else -> EmptyGarden(stringResource(Res.string.history_no_match_garden, garden.name, query), onShowAll)
    }
}

@Composable
private fun NoMatch(query: String) {
    CenteredMessage(
        title = stringResource(Res.string.history_no_match_title, query),
        body = stringResource(Res.string.history_no_match_body),
        modifier = Modifier.padding(top = MessageMargin),
    )
}

@Composable
private fun CenteredMessage(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = MessageMargin),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon()
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun HistoryScreenPreview() {
    GardenTheme {
        HistoryScreen(state = HistoryPreviewData.state, onQueryChange = {}, onItemClick = {})
    }
}

@Preview
@Composable
private fun EmptyHistoryScreenPreview() {
    GardenTheme {
        HistoryScreen(state = HistoryUiState(isLoaded = true), onQueryChange = {}, onItemClick = {})
    }
}

@Preview
@Composable
private fun NoMatchHistoryScreenPreview() {
    GardenTheme {
        HistoryScreen(
            state = HistoryUiState(isLoaded = true, query = "okra", hasHistory = true),
            onQueryChange = {},
            onItemClick = {},
        )
    }
}
