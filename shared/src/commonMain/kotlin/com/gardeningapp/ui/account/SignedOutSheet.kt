package com.gardeningapp.ui.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.online.SignedOut
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_deleted_elsewhere
import com.gardeningapp.shared.resources.account_deleted_elsewhere_body
import com.gardeningapp.shared.resources.account_dismiss
import com.gardeningapp.shared.resources.account_phone_other
import com.gardeningapp.shared.resources.account_sign_in_google
import com.gardeningapp.shared.resources.account_signed_out_line
import com.gardeningapp.shared.resources.account_signed_out_other_phone
import com.gardeningapp.shared.resources.account_signed_out_title
import com.gardeningapp.shared.resources.dismiss
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Says once why she was signed out, and offers to sign in here again. A deleted account has nothing to sign in to. */
@Composable
internal fun SignedOutContent(
    notice: SignedOut,
    gardenCount: Int,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = gardenCount.coerceAtLeast(1)
    if (notice == SignedOut.AccountDeleted) {
        SheetColumn(stringResource(Res.string.account_deleted_elsewhere), modifier) {
            Text(
                pluralStringResource(Res.plurals.account_deleted_elsewhere_body, count),
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.dismiss))
            }
        }
        return
    }
    SheetColumn(stringResource(Res.string.account_signed_out_title), modifier) {
        val line = if (notice is SignedOut.OtherPhone) {
            val phone = notice.model ?: stringResource(Res.string.account_phone_other)
            stringResource(Res.string.account_signed_out_other_phone, phone)
        } else {
            pluralStringResource(Res.plurals.account_signed_out_line, count)
        }
        Text(line, style = MaterialTheme.typography.bodyLarge)
        GoogleButton(onClick = onSignIn, text = stringResource(Res.string.account_sign_in_google))
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.account_dismiss))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SignedOutContentPreview() {
    GardenTheme { SignedOutContent(SignedOut.OtherPhone("Pixel 9"), 1, onSignIn = {}, onDismiss = {}) }
}
