package com.bhc.sandesi.data.remote.gmail

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await

/** Thrown when Gmail access is missing or revoked; the worker reacts by asking the user to reconnect. */
class GmailNotAuthorizedException(message: String) : IOException(message)

/** Outcome of asking Google for Gmail access. */
sealed interface GmailAuthResult {
    data class Token(val accessToken: String) : GmailAuthResult

    /** The user must approve a consent screen; launch [pendingIntent] from an Activity. */
    data class NeedsConsent(val pendingIntent: PendingIntent) : GmailAuthResult

    data class Failed(val reason: String) : GmailAuthResult
}

/**
 * Handles Google's OAuth for the read-only Gmail scope using Google Play Services (no passwords or
 * refresh tokens are stored by us; Play Services keeps the grant and hands out short-lived tokens).
 */
@Singleton
class GmailAuthorizer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val client get() = Identity.getAuthorizationClient(context)

    private val request = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(GMAIL_READONLY_SCOPE)))
        .build()

    /** Safe to call from background code: returns a token, or says that user interaction is required. */
    suspend fun authorize(): GmailAuthResult =
        try {
            val result = client.authorize(request).await()
            val token = result.accessToken
            val pendingIntent = result.pendingIntent
            when {
                result.hasResolution() && pendingIntent != null -> GmailAuthResult.NeedsConsent(pendingIntent)
                token != null -> GmailAuthResult.Token(token)
                else -> GmailAuthResult.Failed("Google returned no access token")
            }
        } catch (e: Exception) {
            GmailAuthResult.Failed(e.message ?: "Authorization failed")
        }

    /** Reads the token out of the Intent returned by the consent screen. */
    fun tokenFromConsentResult(data: Intent?): String? =
        runCatching { client.getAuthorizationResultFromIntent(data).accessToken }.getOrNull()

    /** For the HTTP layer: a valid token or [GmailNotAuthorizedException]. */
    suspend fun requireToken(): String = when (val result = authorize()) {
        is GmailAuthResult.Token -> result.accessToken
        is GmailAuthResult.NeedsConsent -> throw GmailNotAuthorizedException("Gmail consent required")
        is GmailAuthResult.Failed -> throw GmailNotAuthorizedException(result.reason)
    }

    private companion object {
        const val GMAIL_READONLY_SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
    }
}
