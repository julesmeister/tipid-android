package com.julesmeister.tipid.core.auth

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class CognitoTokens(
    val accessToken: String,
    val idToken: String?,
    val refreshToken: String?,
    val expiresInSeconds: Long
)

sealed interface SignInResult {
    data class Success(val tokens: CognitoTokens) : SignInResult
    data class ChallengeRequired(val challenge: String) : SignInResult
}

/*
 * Calls the public Cognito Identity Provider API directly over HTTPS.
 * Unauthenticated operations only need the public client ID.
 * Passwords go straight to Cognito and are never stored by Tipid.
 */
@Singleton
class CognitoAuthClient @Inject constructor() {

    suspend fun signIn(email: String, password: String): SignInResult {
        val body = JSONObject()
            .put("AuthFlow", "USER_PASSWORD_AUTH")
            .put("ClientId", CognitoConfig.CLIENT_ID)
            .put(
                "AuthParameters",
                JSONObject()
                    .put("USERNAME", email)
                    .put("PASSWORD", password)
            )

        val response = call("InitiateAuth", body)
        val result = response.optJSONObject("AuthenticationResult")
            ?: return SignInResult.ChallengeRequired(
                response.optString("ChallengeName", "UNKNOWN")
            )

        return SignInResult.Success(parseTokens(result, fallbackRefreshToken = null))
    }

    suspend fun refresh(refreshToken: String): CognitoTokens {
        val body = JSONObject()
            .put("AuthFlow", "REFRESH_TOKEN_AUTH")
            .put("ClientId", CognitoConfig.CLIENT_ID)
            .put("AuthParameters", JSONObject().put("REFRESH_TOKEN", refreshToken))

        val result = call("InitiateAuth", body).optJSONObject("AuthenticationResult")
            ?: throw CognitoException("NotAuthorizedException", "Session expired.")

        return parseTokens(result, fallbackRefreshToken = refreshToken)
    }

    suspend fun signUp(email: String, password: String, displayName: String) {
        val attributes = JSONArray()
            .put(JSONObject().put("Name", "email").put("Value", email))

        if (displayName.isNotBlank()) {
            attributes.put(JSONObject().put("Name", "name").put("Value", displayName))
        }

        call(
            "SignUp",
            JSONObject()
                .put("ClientId", CognitoConfig.CLIENT_ID)
                .put("Username", email)
                .put("Password", password)
                .put("UserAttributes", attributes)
        )
    }

    suspend fun confirmSignUp(email: String, code: String) {
        call(
            "ConfirmSignUp",
            JSONObject()
                .put("ClientId", CognitoConfig.CLIENT_ID)
                .put("Username", email)
                .put("ConfirmationCode", code)
        )
    }

    suspend fun resendConfirmationCode(email: String) {
        call(
            "ResendConfirmationCode",
            JSONObject()
                .put("ClientId", CognitoConfig.CLIENT_ID)
                .put("Username", email)
        )
    }

    suspend fun forgotPassword(email: String) {
        call(
            "ForgotPassword",
            JSONObject()
                .put("ClientId", CognitoConfig.CLIENT_ID)
                .put("Username", email)
        )
    }

    suspend fun confirmForgotPassword(email: String, code: String, newPassword: String) {
        call(
            "ConfirmForgotPassword",
            JSONObject()
                .put("ClientId", CognitoConfig.CLIENT_ID)
                .put("Username", email)
                .put("ConfirmationCode", code)
                .put("Password", newPassword)
        )
    }

    suspend fun revoke(refreshToken: String) {
        call(
            "RevokeToken",
            JSONObject()
                .put("ClientId", CognitoConfig.CLIENT_ID)
                .put("Token", refreshToken)
        )
    }

    private fun parseTokens(result: JSONObject, fallbackRefreshToken: String?): CognitoTokens =
        CognitoTokens(
            accessToken = result.getString("AccessToken"),
            idToken = result.optString("IdToken").ifBlank { null },
            refreshToken = result.optString("RefreshToken").ifBlank { fallbackRefreshToken },
            expiresInSeconds = result.optLong("ExpiresIn", 3600L)
        )

    private suspend fun call(action: String, body: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            val connection = URL(CognitoConfig.ENDPOINT).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 15_000
                connection.readTimeout = 15_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-amz-json-1.1")
                connection.setRequestProperty(
                    "X-Amz-Target",
                    "AWSCognitoIdentityProviderService.$action"
                )

                connection.outputStream.use { output ->
                    output.write(body.toString().toByteArray(Charsets.UTF_8))
                }

                val status = connection.responseCode
                val stream =
                    if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val json = if (text.isBlank()) JSONObject() else JSONObject(text)

                if (status !in 200..299) {
                    val code = json.optString("__type").substringAfterLast('#')
                    throw CognitoException(code, CognitoErrors.message(code, json.optString("message")))
                }

                json
            } catch (exception: CognitoException) {
                throw exception
            } catch (exception: IOException) {
                throw CognitoException(
                    CognitoErrors.NETWORK_ERROR,
                    CognitoErrors.message(CognitoErrors.NETWORK_ERROR, null)
                )
            } catch (exception: JSONException) {
                throw CognitoException("InvalidResponse", "Unexpected response from the sign-in service.")
            } finally {
                connection.disconnect()
            }
        }
}
