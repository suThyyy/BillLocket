package com.billlocket.app.di

import com.billlocket.app.network.AuthInterceptor
import com.billlocket.app.network.BackendSettingsStore
import com.billlocket.app.network.EncryptedTokenStore
import com.billlocket.app.network.HttpTokenRefresher
import com.billlocket.app.network.SessionInvalidator
import com.billlocket.app.network.SessionManager
import com.billlocket.app.network.TokenAuthenticator
import com.billlocket.app.network.TokenStore
import dagger.Binds
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import okhttp3.Interceptor
import okhttp3.OkHttpClient

/** Client without auth; parent of the app client (shares its pool/dispatcher) and used for `/auth/refresh`. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BaseHttpClient

/** Network interceptors contributed by the debug/benchmark/before source sets (e.g. throttling). Empty in release. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PerfNetworkInterceptors

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkBindings {
    @Binds @Singleton abstract fun bindTokenStore(implementation: EncryptedTokenStore): TokenStore

    @Multibinds @PerfNetworkInterceptors abstract fun perfNetworkInterceptors(): Set<Interceptor>
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    @BaseHttpClient
    fun provideBaseClient(@PerfNetworkInterceptors interceptors: Set<@JvmSuppressWildcards Interceptor>): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .apply { interceptors.forEach(::addNetworkInterceptor) }
            .build()

    @Provides
    @Singleton
    fun provideClient(
        @BaseHttpClient base: OkHttpClient,
        tokens: TokenStore,
        settings: BackendSettingsStore,
        session: Lazy<SessionManager>,
    ): OkHttpClient = base.newBuilder()
        .addInterceptor(AuthInterceptor(tokens))
        .authenticator(
            TokenAuthenticator(
                tokens = tokens,
                refresher = HttpTokenRefresher(base, settings::currentBaseUrl),
                invalidator = SessionInvalidator { session.get().onSessionExpired() },
            ),
        )
        .build()
}
