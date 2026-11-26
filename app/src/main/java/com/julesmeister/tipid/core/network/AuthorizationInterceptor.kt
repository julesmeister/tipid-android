package com.julesmeister.tipid.core.network

import com.apollographql.apollo.api.http.HttpRequest
import com.apollographql.apollo.api.http.HttpResponse
import com.apollographql.apollo.network.http.HttpInterceptor
import com.apollographql.apollo.network.http.HttpInterceptorChain
import com.julesmeister.tipid.core.auth.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthorizationInterceptor @Inject constructor(
    private val authRepository: AuthRepository
) : HttpInterceptor {

    override suspend fun intercept(
        request: HttpRequest,
        chain: HttpInterceptorChain
    ): HttpResponse {
        val accessToken =
            authRepository.freshAccessToken()

        val authenticatedRequest =
            if (accessToken.isNullOrBlank()) {
                request
            } else {
                request.newBuilder()
                    .addHeader(
                        "Authorization",
                        "Bearer $accessToken"
                    )
                    .build()
            }

        return chain.proceed(
            authenticatedRequest
        )
    }
}
