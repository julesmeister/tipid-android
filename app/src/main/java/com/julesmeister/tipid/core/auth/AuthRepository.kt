package com.julesmeister.tipid.core.auth

import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.ResponseTypeValues

@Singleton
class AuthRepository @Inject constructor(
    @ApplicationContext
    context: Context,
    private val tokenStore: TokenStore
) {
    private val authorizationService =
        AuthorizationService(context)

    private var authState =
        tokenStore.read()

    private val mutableSession =
        MutableStateFlow(
            AuthSession(
                isAuthenticated =
                    authState.isAuthorized,
                accessToken =
                    authState.accessToken
            )
        )

    val session: StateFlow<AuthSession> =
        mutableSession.asStateFlow()

    fun createAuthorizationIntent(): Intent {
        val request =
            AuthorizationRequest.Builder(
                AuthConfig.serviceConfiguration,
                AuthConfig.CLIENT_ID,
                ResponseTypeValues.CODE,
                AuthConfig.redirectUri
            )
                .setScopes(AuthConfig.scopes)
                .build()

        return authorizationService
            .getAuthorizationRequestIntent(
                request
            )
    }

    suspend fun handleAuthorizationResult(
        intent: Intent?
    ): Result<Unit> {
        if (intent == null) {
            return Result.failure(
                IllegalStateException(
                    "No Cognito authorization result was returned."
                )
            )
        }

        val response =
            AuthorizationResponse.fromIntent(
                intent
            )

        val exception =
            AuthorizationException.fromIntent(
                intent
            )

        if (response == null) {
            return Result.failure(
                exception
                    ?: IllegalStateException(
                        "Cognito authorization failed."
                    )
            )
        }

        authState =
            AuthState(
                response,
                exception
            )

        tokenStore.write(authState)

        return exchangeAuthorizationCode(
            response
        )
    }

    suspend fun freshAccessToken(): String? {
        if (!authState.isAuthorized) {
            return null
        }

        return suspendCancellableCoroutine {
                continuation ->

            authState.performActionWithFreshTokens(
                authorizationService
            ) { accessToken, _, exception ->
                if (exception != null) {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }

                    return@performActionWithFreshTokens
                }

                tokenStore.write(authState)
                publishSession()

                if (continuation.isActive) {
                    continuation.resume(accessToken)
                }
            }
        }
    }

    fun logout() {
        authState = AuthState()
        tokenStore.clear()
        publishSession()
    }

    private suspend fun exchangeAuthorizationCode(
        response: AuthorizationResponse
    ): Result<Unit> =
        suspendCancellableCoroutine {
                continuation ->

            authorizationService.performTokenRequest(
                response.createTokenExchangeRequest()
            ) { tokenResponse, exception ->
                authState.update(
                    tokenResponse,
                    exception
                )

                tokenStore.write(authState)
                publishSession()

                val result =
                    if (
                        exception == null &&
                        tokenResponse != null &&
                        authState.isAuthorized
                    ) {
                        Result.success(Unit)
                    } else {
                        Result.failure(
                            exception
                                ?: IllegalStateException(
                                    "Cognito token exchange failed."
                                )
                        )
                    }

                if (continuation.isActive) {
                    continuation.resume(result)
                }
            }
        }

    private fun publishSession() {
        mutableSession.value =
            AuthSession(
                isAuthenticated =
                    authState.isAuthorized,
                accessToken =
                    authState.accessToken
            )
    }
}
