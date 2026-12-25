package com.gardeningapp.ui.components

import com.gardeningapp.data.AreaOverlapException
import com.gardeningapp.data.UndoRepository
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.shared.resources.reminder_message_undo_failed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** The Undo of a [Message]: takes the action back, and says in [message] when it can't. */
class MessageUndo(
    private val undos: UndoRepository,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<Message?>,
) {
    /** [onReturned] gets a planting that the Undo put back in the ground. */
    fun undo(shown: Message, onReturned: suspend (plantingId: Long) -> Unit = {}) {
        val undo = shown.undo ?: return
        message.compareAndSet(shown, null)
        scope.launch {
            try {
                undos.undo(undo)
                undo.clearedPlantingId?.let { onReturned(it) }
            } catch (e: AreaOverlapException) {
                message.value = Message(Res.string.reminder_message_undo_failed, shown.args.take(1))
            } catch (e: IllegalStateException) {
                message.value = Message(Res.string.reminder_message_save_failed)
            }
        }
    }
}
