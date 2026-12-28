package com.aurox.gotham.di

import com.squareup.moshi.Moshi
import com.aurox.gotham.BuildConfig
import com.aurox.gotham.data.remote.GeoSearchApi
import com.aurox.gotham.data.remote.NycOpenDataApi
import com.aurox.gotham.data.remote.ParkingApi
import com.aurox.gotham.util.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .build()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = if (BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BODY
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
                }
            )
            .connectTimeout(Constants.API_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(Constants.API_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(Constants.API_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        moshi: Moshi
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.NYC_OPEN_DATA_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    @Named("geosearch")
    fun provideGeoSearchRetrofit(
        okHttpClient: OkHttpClient,
        moshi: Moshi
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.GEOSEARCH_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    fun provideGeoSearchApi(@Named("geosearch") retrofit: Retrofit): GeoSearchApi {
        return retrofit.create(GeoSearchApi::class.java)
    }

    @Provides
    @Singleton
    fun provideNycOpenDataApi(retrofit: Retrofit): NycOpenDataApi {
        return retrofit.create(NycOpenDataApi::class.java)
    }

    @Provides
    @Singleton
    fun provideParkingApi(retrofit: Retrofit): ParkingApi {
        return retrofit.create(ParkingApi::class.java)
    }
}
