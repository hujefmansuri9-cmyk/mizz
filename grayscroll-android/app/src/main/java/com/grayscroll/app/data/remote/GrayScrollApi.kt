package com.grayscroll.app.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

data class DailyAppTotalsDto(
    val instagram: Int = 0,
    val youtube: Int = 0,
    val facebook: Int = 0,
    val snapchat: Int = 0
)

/**
 * Privacy-preserving payload: strictly daily aggregate integers per app.
 * Never includes video titles, timestamps of individual swipes, or screen content.
 */
data class DailySyncRequest(
    val date: String,
    val totalReels: Int,
    val appTotals: DailyAppTotalsDto,
    val dailyLimit: Int,
    val grayscaleTriggered: Boolean
)

data class RemoteFocusScheduleDto(
    val name: String,
    val modeType: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysMask: Int = 127,
    val enabled: Boolean = true
)

data class RemoteLimitsDto(
    val globalDailyLimit: Int,
    val perAppEnabled: Boolean,
    val instagramLimit: Int,
    val youtubeLimit: Int,
    val facebookLimit: Int,
    val snapchatLimit: Int
)

data class RemoteConfigResponse(
    val limits: RemoteLimitsDto,
    val focusSchedules: List<RemoteFocusScheduleDto> = emptyList(),
    val updatedAt: String? = null
)

data class PairDeviceRequest(
    val pairingCode: String,
    val deviceName: String = "Android Phone"
)

data class PairDeviceResponse(
    val token: String,
    val user: PairedUserDto
)

data class PairedUserDto(
    val id: String,
    val email: String,
    val name: String
)

interface GrayScrollApi {

    @POST("api/sync/pair")
    suspend fun pairDevice(@Body request: PairDeviceRequest): PairDeviceResponse

    @POST("api/sync/daily")
    suspend fun uploadDailyTotals(
        @Header("Authorization") bearerToken: String,
        @Body payload: DailySyncRequest
    ): RemoteConfigResponse

    @GET("api/sync/config")
    suspend fun fetchRemoteConfig(
        @Header("Authorization") bearerToken: String
    ): RemoteConfigResponse
}

object GrayScrollApiFactory {
    fun create(baseUrl: String): GrayScrollApi {
        val normalized = baseUrl.trim().trimEnd('/').ifBlank { "http://10.0.2.2:4000" } + "/"
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GrayScrollApi::class.java)
    }
}
