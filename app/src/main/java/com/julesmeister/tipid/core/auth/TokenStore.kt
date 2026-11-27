package com.julesmeister.tipid.core.auth

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class StoredSession(
    val accessToken: String,
    val idToken: String?,
    val refreshToken: String?,
    val email: String?,
    val expiresAtEpochMillis: Long
)

/*
 * Stores Cognito tokens in app-private preferences.
 * Passwords are never written here.
 */
@Singleton
class TokenStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun read(): StoredSession? {
        val accessToken = preferences.getString(KEY_ACCESS, null) ?: return null

        return StoredSession(
            accessToken = accessToken,
            idToken = preferences.getString(KEY_ID, null),
            refreshToken = preferences.getString(KEY_REFRESH, null),
            email = preferences.getString(KEY_EMAIL, null),
            expiresAtEpochMillis = preferences.getLong(KEY_EXPIRES, 0L)
        )
    }

    fun write(session: StoredSession) {
        preferences.edit()
            .putString(KEY_ACCESS, session.accessToken)
            .putString(KEY_ID, session.idToken)
            .putString(KEY_REFRESH, session.refreshToken)
            .putString(KEY_EMAIL, session.email)
            .putLong(KEY_EXPIRES, session.expiresAtEpochMillis)
            .apply()
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "tipid_cognito_session"
        const val KEY_ACCESS = "access_token"
        const val KEY_ID = "id_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_EMAIL = "email"
        const val KEY_EXPIRES = "expires_at"
    }
}
