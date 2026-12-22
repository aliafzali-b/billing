package app.billing.core.googleauth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch

enum class SheetAccess { GRANTED, DENIED, FAILED }

/**
 * Returns a function that asks for access to the user's Google Sheet. Google shows its sign-in and
 * consent screen only when access has not been granted yet.
 */
@Composable
fun rememberSheetAccessLauncher(onResult: (SheetAccess) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)

    val consent = rememberLauncherForActivityResult(StartIntentSenderForResult()) { result ->
        val access = if (result.resultCode != Activity.RESULT_OK) {
            SheetAccess.DENIED
        } else {
            try {
                Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(result.data)
                SheetAccess.GRANTED
            } catch (e: ApiException) {
                logAuthorizationFailure(e)
                SheetAccess.FAILED
            }
        }
        currentOnResult(access)
    }

    return {
        scope.launch {
            try {
                val pendingIntent = authorizeSheetAccess(context).pendingIntent
                if (pendingIntent == null) {
                    currentOnResult(SheetAccess.GRANTED)
                } else {
                    consent.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                }
            } catch (e: ApiException) {
                logAuthorizationFailure(e)
                currentOnResult(SheetAccess.FAILED)
            }
        }
    }
}
