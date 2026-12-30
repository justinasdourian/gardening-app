package com.gardeningapp.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.Garden
import com.gardeningapp.data.GardenList
import com.gardeningapp.data.codePointLength
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_signed_in_name
import com.gardeningapp.shared.resources.done
import com.gardeningapp.shared.resources.signed_in_from_account
import com.gardeningapp.shared.resources.signed_in_from_phone
import com.gardeningapp.shared.resources.signed_in_gardens_body
import com.gardeningapp.shared.resources.signed_in_gardens_title
import com.gardeningapp.ui.components.NameField
import com.gardeningapp.ui.gardens.GardenPlan
import com.gardeningapp.ui.gardens.GardenSummary
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Lists every garden after signing in added hers to the account's. One that took a new name can be renamed here.
 * [onDone] gets the names she changed, by garden.
 */
@Composable
internal fun JoinedGardensContent(
    gardens: List<JoinedGarden>,
    onDone: (Map<Long, String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val names = remember { mutableStateMapOf<Long, String>() }
    val all = gardens.map { CropNames.key(names[it.summary.garden.id] ?: it.summary.garden.name) }
    val isValid = all.toSet().size == all.size && names.values.all { isName(it) }
    SheetColumn(stringResource(Res.string.signed_in_gardens_title, gardens.size), modifier) {
        Text(stringResource(Res.string.signed_in_gardens_body), style = MaterialTheme.typography.bodyLarge)
        val (theirs, mine) = gardens.partition { it.isFromAccount }
        Label(stringResource(Res.string.signed_in_from_account))
        theirs.forEach { GardenLine(it.summary) }
        Label(stringResource(Res.string.signed_in_from_phone))
        mine.forEach { joined ->
            val garden = joined.summary.garden
            if (joined.wasRenamed) {
                val label = stringResource(Res.string.a11y_signed_in_name, garden.name)
                GardenLine(joined.summary) {
                    NameField(
                        value = names[garden.id] ?: garden.name,
                        onValueChange = { names[garden.id] = it.take(GardenList.MAX_NAME_LENGTH) },
                        label = label,
                        placeholder = garden.name,
                        suggestions = emptyList(),
                        imeAction = ImeAction.Done,
                    )
                }
            } else {
                GardenLine(joined.summary)
            }
        }
        Button(onClick = { onDone(names.toMap()) }, enabled = isValid, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.done))
        }
    }
}

private fun isName(raw: String): Boolean {
    val name = CropNames.clean(raw)
    return name.isNotEmpty() && name.codePointLength() <= GardenList.MAX_NAME_LENGTH
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun GardenLine(summary: GardenSummary, field: (@Composable () -> Unit)? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium), verticalAlignment = Alignment.CenterVertically) {
        GardenPlan(summary)
        Column(Modifier.fillMaxWidth()) {
            if (field == null) {
                Text(
                    summary.garden.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                field()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun JoinedGardensContentPreview() {
    val home = GardenSummary(Garden(1, "Home", null, null), emptyList(), emptyList())
    val plot = GardenSummary(Garden(2, "My garden 2", null, null), emptyList(), emptyList())
    val joined = listOf(
        JoinedGarden(home, isFromAccount = true, wasRenamed = false),
        JoinedGarden(plot, isFromAccount = false, wasRenamed = true),
    )
    GardenTheme { JoinedGardensContent(joined, onDone = {}) }
}
