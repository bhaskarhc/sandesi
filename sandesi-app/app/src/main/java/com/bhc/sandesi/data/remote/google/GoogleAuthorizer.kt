package com.bhc.sandesi.data.remote.google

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

/** The Google services Sandesi talks to, each with its own minimal OAuth scope (asked separately). */
enum class GoogleService(val scope: String, val label: String) {
    GMAIL("https://www.googleapis.com/auth/gmail.readonly", "Gmail"),
    CALENDAR("https://www.googleapis.com/auth/calendar.events", "Google Calendar"),
}

/** Thrown when access to a Google service is missing or revoked; callers react by asking the user to reconnect. */
class GoogleNotAuthorizedException(message: String) : IOException(message)

/** Outcome of asking Google for access to one service. */
sealed interface GoogleAuthResult {
    data class Token(val accessToken: String) : GoogleAuthResult

    /** The user must approve a consent screen; launch [pendingIntent] from an Activity. */
    data class NeedsConsent(val pendingIntent: PendingIntent) : GoogleAuthResult

    data class Failed(val reason: String) : GoogleAuthResult
}

/**
 * Handles Google's OAuth through Google Play Services. We never see or store passwords or refresh
 * tokens: Play Services keeps the user's grant and hands out short-lived access tokens on demand.
 * Each [GoogleService] is requested on its own (incremental authorization), so a user can allow
 * Calendar without allowing Gmail and vice versa.
 */
@Singleton
class GoogleAuthorizer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val client get() = Identity.getAuthorizationClient(context)

    private fun requestFor(service: GoogleService) =
        AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(service.scope))).build()

    /** Safe to call from background code: returns a token, or says that user interaction is required. */
    suspend fun authorize(service: GoogleService): GoogleAuthResult =
        try {
            val result = client.authorize(requestFor(service)).await()
            val token = result.accessToken
            val pendingIntent = result.pendingIntent
            when {
                result.hasResolution() && pendingIntent != null -> GoogleAuthResult.NeedsConsent(pendingIntent)
                token != null -> GoogleAuthResult.Token(token)
                else -> GoogleAuthResult.Failed("Google returned no access token")
            }
        } catch (e: Exception) {
            GoogleAuthResult.Failed(e.message ?: "Authorization failed")
        }

    /** Reads the token out of the Intent returned by the consent screen. */
    fun tokenFromConsentResult(data: Intent?): String? =
        runCatching { client.getAuthorizationResultFromIntent(data).accessToken }.getOrNull()

    /** For the HTTP layer: a valid token or [GoogleNotAuthorizedException]. */
    suspend fun requireToken(service: GoogleService): String = when (val result = authorize(service)) {
        is GoogleAuthResult.Token -> result.accessToken
        is GoogleAuthResult.NeedsConsent -> throw GoogleNotAuthorizedException("${service.label} consent required")
        is GoogleAuthResult.Failed -> throw GoogleNotAuthorizedException(result.reason)
    }
}
