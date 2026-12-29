package com.gardeningapp.ui.seeds

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_delete_body
import com.gardeningapp.shared.resources.packet_delete_confirm
import com.gardeningapp.shared.resources.packet_delete_keep
import com.gardeningapp.shared.resources.packet_delete_title
import com.gardeningapp.ui.components.UndoWarningText
import org.jetbrains.compose.resources.stringResource

/**
 * The sheet for packet [packetId]. [onDelete] is called with the packet's name once it is deleted, after which
 * the sheet closes itself; a packet that disappears some other way just closes it. [onOpenPlanting] opens a
 * planting from its list in History details; [onEdit] opens the Edit packet form. [isReadOnly] shows the packet
 * without any of those actions.
 */
@Composable
fun PacketSheetRoute(
    packetId: Long,
    onDismiss: () -> Unit,
    onDelete: (name: String) -> Unit,
    onOpenPlanting: (plantingId: Long) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    isReadOnly: Boolean = false,
    viewModel: PacketSheetViewModel = viewModel(
        key = "packet-sheet-$packetId",
        factory = PacketSheetViewModel.factory(LocalAppContainer.current, packetId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isDeleteAsked by rememberSaveable { mutableStateOf(false) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(state.isGone) { if (state.isGone) currentOnDismiss() }
    val details = state.details ?: return
    PacketSheet(
        details = details,
        canDelete = state.canDelete,
        onOpenPlanting = onOpenPlanting,
        onEdit = onEdit,
        onDelete = { isDeleteAsked = true },
        onDismiss = onDismiss,
        modifier = modifier,
        isReadOnly = isReadOnly,
    )
    if (isDeleteAsked) {
        val packet = details.packet
        val name = listOfNotNull(packet.variety ?: packet.cropName, packet.year).joinToString(" ")
        AlertDialog(
            onDismissRequest = { isDeleteAsked = false },
            title = { Text(stringResource(Res.string.packet_delete_title)) },
            text = { UndoWarningText(stringResource(Res.string.packet_delete_body, name)) },
            dismissButton = {
                TextButton(onClick = { isDeleteAsked = false }) { Text(stringResource(Res.string.packet_delete_keep)) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isDeleteAsked = false
                        onDelete(name)
                        viewModel.delete()
                    },
                ) { Text(stringResource(Res.string.packet_delete_confirm), color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}
