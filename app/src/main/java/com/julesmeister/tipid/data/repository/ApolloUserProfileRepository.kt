package com.julesmeister.tipid.data.repository

import com.apollographql.apollo.ApolloClient
import com.julesmeister.tipid.domain.model.UserProfile
import com.julesmeister.tipid.domain.repository.UserProfileRepository
import com.julesmeister.tipid.graphql.CompleteProfileMutation
import com.julesmeister.tipid.graphql.MeQuery
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApolloUserProfileRepository @Inject constructor(
    private val apolloClient: ApolloClient
) : UserProfileRepository {

    override suspend fun me(): Result<UserProfile?> =
        runCatching {
            val response =
                apolloClient
                    .query(MeQuery())
                    .execute()

            if (response.hasErrors()) {
                error(
                    response.errors
                        ?.joinToString {
                                graphQlError ->
                            graphQlError.message
                        }
                        .orEmpty()
                        .ifBlank {
                            "Unable to load Tipid profile."
                        }
                )
            }

            response.data?.me?.let {
                    profile ->
                UserProfile(
                    id = profile.id,
                    username = profile.username,
                    displayName =
                        profile.displayName,
                    email = profile.email
                )
            }
        }

    override suspend fun completeProfile(
        username: String,
        displayName: String
    ): Result<UserProfile> =
        runCatching {
            val response =
                apolloClient.mutation(
                    CompleteProfileMutation(
                        username = username,
                        displayName =
                            displayName
                    )
                ).execute()

            if (response.hasErrors()) {
                error(
                    response.errors
                        ?.joinToString {
                                graphQlError ->
                            graphQlError.message
                        }
                        .orEmpty()
                        .ifBlank {
                            "Unable to create Tipid profile."
                        }
                )
            }

            val profile =
                response.data?.completeProfile
                    ?: error(
                        "Backend returned no profile."
                    )

            UserProfile(
                id = profile.id,
                username = profile.username,
                displayName =
                    profile.displayName,
                email = profile.email
            )
        }
}
