package com.julesmeister.tipid.core.auth

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import net.openid.appauth.AuthState

@Singleton
class TokenStore @Inject constructor(
    @ApplicationContext
    private val context: Context
) {
    private val preferences =
        context.getSharedPreferences(
            "tipid_auth_state",
            Context.MODE_PRIVATE
        )

    fun read(): AuthState {
        val serialized =
            preferences.getString(
                "auth_state",
                null
            )

        if (serialized.isNullOrBlank()) {
            return AuthState()
        }

        return runCatching {
            AuthState.jsonDeserialize(
                serialized
            )
        }.getOrElse {
            AuthState()
        }
    }

    fun write(
        authState: AuthState
    ) {
        preferences.edit()
            .putString(
                "auth_state",
                authState.jsonSerializeString()
            )
            .apply()
    }

    fun clear() {
        preferences.edit()
            .remove("auth_state")
            .apply()
    }
}
