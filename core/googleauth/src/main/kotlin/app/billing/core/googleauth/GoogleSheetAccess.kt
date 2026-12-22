package app.billing.core.googleauth

import android.content.Context
import android.util.Log
import app.billing.shared.domain.SheetAccessTokenProvider
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.tasks.await
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val googleAuthModule = module {
    singleOf(::GoogleAccessTokenProvider) { bind<SheetAccessTokenProvider>() }
}

internal class GoogleAccessTokenProvider(private val context: Context) : SheetAccessTokenProvider {
    override suspend fun accessToken(): String? {
        val result = authorizeSheetAccess(context)
        return if (result.hasResolution()) null else result.accessToken
    }
}

/** Limits access to files this app created. It cannot see the user's other files. */
private const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

internal suspend fun authorizeSheetAccess(context: Context): AuthorizationResult {
    val request = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
        .build()
    return Identity.getAuthorizationClient(context).authorize(request).await()
}

/** Status 10 means that the package name or SHA-1 does not match the OAuth client in Google Cloud. */
internal fun logAuthorizationFailure(error: ApiException) {
    Log.w("GoogleAuth", "Authorization failed with status ${error.statusCode}")
}
