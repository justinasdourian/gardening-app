package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val SegmentMinHeight = 48.dp

/** Whether the seed went in as seed or as plants. Neither is picked while [sowing] is null. */
@Composable
fun SowingField(sowing: Sowing?, onSowingChange: (Sowing) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = stringResource(R.string.form_method),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        val options = listOf(Sowing.Sown to R.string.form_method_sown, Sowing.Planted to R.string.form_method_planted)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().selectableGroup()) {
            options.forEachIndexed { index, (option, label) ->
                SegmentedButton(
                    selected = sowing == option,
                    onClick = { onSowingChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    modifier = Modifier.heightIn(min = SegmentMinHeight),
                    icon = {},
                    label = { Text(stringResource(label)) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SowingFieldPreview() {
    GardenTheme {
        SowingField(sowing = Sowing.Planted, onSowingChange = {}, modifier = Modifier.padding(Spacing.Large))
    }
}

@Preview(showBackground = true)
@Composable
private fun SowingFieldUnpickedPreview() {
    GardenTheme { SowingField(sowing = null, onSowingChange = {}, modifier = Modifier.padding(Spacing.Large)) }
}
