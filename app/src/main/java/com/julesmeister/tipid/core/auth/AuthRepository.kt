package com.julesmeister.tipid.core.auth

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class AuthRepository @Inject constructor(
    private val client: CognitoAuthClient,
    private val tokenStore: TokenStore
) {
    private val refreshMutex = Mutex()

    @Volatile
    private var stored: StoredSession? = tokenStore.read()

    private val mutableSession = MutableStateFlow(stored.toAuthSession())

    val session: StateFlow<AuthSession> = mutableSession.asStateFlow()

    suspend fun signIn(email: String, password: String): Result<Unit> =
        runCatching {
            when (val result = client.signIn(email, password)) {
                is SignInResult.Success -> refreshMutex.withLock { save(result.tokens, email) }
                is SignInResult.ChallengeRequired -> throw CognitoException(
                    result.challenge,
                    "This account needs an extra sign-in step that Tipid doesn't support yet."
                )
            }
        }

    suspend fun signUp(email: String, password: String, displayName: String): Result<Unit> =
        runCatching { client.signUp(email, password, displayName) }

    suspend fun confirmSignUp(email: String, code: String): Result<Unit> =
        runCatching { client.confirmSignUp(email, code) }

    suspend fun resendCode(email: String): Result<Unit> =
        runCatching { client.resendConfirmationCode(email) }

    suspend fun requestPasswordReset(email: String): Result<Unit> =
        runCatching { client.forgotPassword(email) }

    suspend fun confirmPasswordReset(email: String, code: String, newPassword: String): Result<Unit> =
        runCatching { client.confirmForgotPassword(email, code, newPassword) }

    /*
     * Returns a valid access token, refreshing it with the refresh token when
     * it is about to expire. Used by the Apollo AuthorizationInterceptor.
     */
    suspend fun freshAccessToken(): String? {
        val current = stored ?: return null

        if (isUsable(current)) {
            return current.accessToken
        }

        return refreshMutex.withLock {
            val latest = stored ?: return@withLock null

            if (isUsable(latest)) {
                return@withLock latest.accessToken
            }

            val refreshToken = latest.refreshToken
            if (refreshToken == null) {
                clearSession()
                return@withLock null
            }

            try {
                val tokens = client.refresh(refreshToken)
                save(tokens, latest.email)
                tokens.accessToken
            } catch (exception: CognitoException) {
                if (exception.code != CognitoErrors.NETWORK_ERROR) {
                    clearSession()
                }
                null
            }
        }
    }

    suspend fun signOut() {
        val refreshToken = refreshMutex.withLock {
            val token = stored?.refreshToken
            clearSession()
            token
        }
        if (refreshToken != null) {
            runCatching { client.revoke(refreshToken) }
        }
    }

    private fun isUsable(session: StoredSession): Boolean =
        System.currentTimeMillis() < session.expiresAtEpochMillis - EXPIRY_SKEW_MILLIS

    private fun save(tokens: CognitoTokens, email: String?) {
        val session = StoredSession(
            accessToken = tokens.accessToken,
            idToken = tokens.idToken,
            refreshToken = tokens.refreshToken,
            email = email,
            expiresAtEpochMillis = System.currentTimeMillis() + tokens.expiresInSeconds * 1000L
        )
        tokenStore.write(session)
        stored = session
        mutableSession.value = session.toAuthSession()
    }

    private fun clearSession() {
        stored = null
        tokenStore.clear()
        mutableSession.value = AuthSession(isAuthenticated = false, accessToken = null)
    }

    private companion object {
        const val EXPIRY_SKEW_MILLIS = 60_000L
    }
}

private fun StoredSession?.toAuthSession(): AuthSession =
    AuthSession(
        isAuthenticated = this != null,
        accessToken = this?.accessToken,
        email = this?.email
    )
