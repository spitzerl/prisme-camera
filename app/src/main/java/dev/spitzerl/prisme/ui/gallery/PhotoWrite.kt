package dev.spitzerl.prisme.ui.gallery

import android.app.Activity
import android.content.IntentSender
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Launches the MediaStore write-consent dialog and invokes [onApproved] once
 * Android granted temporary write access to the URI.
 */
@Composable
internal fun rememberConsentLauncher(
    onApproved: () -> Unit,
    onCancelled: () -> Unit,
): (IntentSender) -> Unit {
    val approved by rememberUpdatedState(onApproved)
    val cancelled by rememberUpdatedState(onCancelled)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) approved() else cancelled()
    }
    return remember(launcher) {
        { sender: IntentSender ->
            launcher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }
}
