package com.gardeningapp.ui.account

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Garden
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.gardens.GardenPlan
import com.gardeningapp.ui.gardens.GardenSummary
import com.gardeningapp.ui.theme.GardenTheme

private val PhoneWidth = 148.dp
private val PhoneHeight = 214.dp
private val PhoneOutline = 3.dp
private val PlanSide = 128.dp
private val CloudSide = 72.dp
private val CloudIcon = strokeIcon(
    "Saved online",
    "M7 18a4.5 4.5 0 0 1-.5-9A6 6 0 0 1 18 10a4 4 0 0 1-.5 8zM9 13.5l2 2 4-4",
)

/** Her own garden on a phone, with a cloud and a check: saved online. */
@Composable
fun SavedGardenPicture(garden: GardenSummary, modifier: Modifier = Modifier) {
    Box(modifier.size(PhoneWidth + CloudSide / 2, PhoneHeight + CloudSide / 4)) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(PhoneWidth, PhoneHeight)
                .border(PhoneOutline, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            GardenPlan(garden, side = PlanSide)
        }
        Icon(
            imageVector = CloudIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.TopEnd).size(CloudSide).padding(4.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedGardenPicturePreview() {
    GardenTheme { SavedGardenPicture(GardenSummary(Garden(1, "My garden", null, null), emptyList(), emptyList())) }
}
