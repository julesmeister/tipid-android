package com.julesmeister.tipid.core.auth

import android.net.Uri
import com.julesmeister.tipid.BuildConfig
import net.openid.appauth.AuthorizationServiceConfiguration

object AuthConfig {

    const val CLIENT_ID: String =
        BuildConfig.COGNITO_CLIENT_ID

    val redirectUri: Uri =
        Uri.parse(
            BuildConfig.COGNITO_REDIRECT_URI
        )

    val serviceConfiguration =
        AuthorizationServiceConfiguration(
            Uri.parse(
                BuildConfig.COGNITO_DOMAIN +
                    "/oauth2/authorize"
            ),
            Uri.parse(
                BuildConfig.COGNITO_DOMAIN +
                    "/oauth2/token"
            )
        )

    val scopes =
        listOf(
            "openid",
            "email",
            "profile"
        )
}
