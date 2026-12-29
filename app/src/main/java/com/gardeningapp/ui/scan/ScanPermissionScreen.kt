package com.gardeningapp.ui.scan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.scan_close
import com.gardeningapp.shared.resources.scan_permission_body
import com.gardeningapp.shared.resources.scan_permission_settings
import com.gardeningapp.shared.resources.scan_permission_title
import com.gardeningapp.shared.resources.scan_type_it_in
import com.gardeningapp.ui.components.ScanIcon
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val CloseIcon = strokeIcon("Close", "M6 6l12 12M18 6L6 18")
private val BadgeSize = 96.dp
private val BadgeIconSize = 48.dp
private val ButtonHeight = 48.dp
private val OutlineWidth = 1.5.dp

/** Shown when the gardener has declined the camera: why it's wanted, and both ways forward. */
@Composable
fun ScanPermissionScreen(
    onOpenSettings: () -> Unit,
    onTypeIn: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            IconButton(onClick = onClose, modifier = Modifier.padding(Spacing.Small)) {
                Icon(CloseIcon, contentDescription = stringResource(Res.string.scan_close))
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.Large),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.ExtraLarge),
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Icon(
                        ScanIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding((BadgeSize - BadgeIconSize) / 2).size(BadgeIconSize),
                    )
                }
                Text(
                    text = stringResource(Res.string.scan_permission_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.scan_permission_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onOpenSettings, modifier = Modifier.heightIn(min = ButtonHeight)) {
                    Text(stringResource(Res.string.scan_permission_settings), fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onTypeIn,
                    modifier = Modifier.heightIn(min = ButtonHeight),
                    border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.primary),
                ) {
                    Text(stringResource(Res.string.scan_type_it_in), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Preview
@Composable
private fun ScanPermissionScreenPreview() {
    GardenTheme { ScanPermissionScreen(onOpenSettings = {}, onTypeIn = {}, onClose = {}) }
}
