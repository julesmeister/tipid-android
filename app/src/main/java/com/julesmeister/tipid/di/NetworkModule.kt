package com.julesmeister.tipid.di

import com.apollographql.apollo.ApolloClient
import com.julesmeister.tipid.BuildConfig
import com.julesmeister.tipid.core.network.AuthorizationInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideApolloClient(
        authorizationInterceptor:
            AuthorizationInterceptor
    ): ApolloClient {
        return ApolloClient.Builder()
            .serverUrl(
                BuildConfig.GRAPHQL_BASE_URL
            )
            .addHttpInterceptor(
                authorizationInterceptor
            )
            .build()
    }
}
