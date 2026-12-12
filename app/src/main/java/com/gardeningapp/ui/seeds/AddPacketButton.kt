package com.gardeningapp.ui.seeds

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme

private val PlusIcon = strokeIcon("Add", "M12 5v14M5 12h14")
private val ButtonHeight = 52.dp

/** The pill that floats at the bottom center of the Seeds list. */
@Composable
internal fun AddPacketButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ButtonHeight),
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Icon(PlusIcon, contentDescription = null)
        Text(
            text = stringResource(R.string.seeds_add_packet),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Preview
@Composable
private fun AddPacketButtonPreview() {
    GardenTheme { AddPacketButton(onClick = {}) }
}
