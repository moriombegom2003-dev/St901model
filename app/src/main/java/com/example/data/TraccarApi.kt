package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Credentials
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class TraccarDeviceDto(
    val id: Long,
    val name: String,
    val uniqueId: String,
    val status: String? = null,
    val lastUpdate: String? = null,
    val positionId: Long? = null
)

@JsonClass(generateAdapter = true)
data class TraccarAttributesDto(
    val batteryLevel: Double? = null,
    val ignition: Boolean? = null,
    val motion: Boolean? = null,
    val totalDistance: Double? = null
)

@JsonClass(generateAdapter = true)
data class TraccarPositionDto(
    val id: Long,
    val deviceId: Long,
    val latitude: Double,
    val longitude: Double,
    val speed: Double = 0.0, // Traccar returns knots
    val course: Double = 0.0,
    val valid: Boolean = true,
    val fixTime: String? = null,
    val deviceTime: String? = null,
    val attributes: TraccarAttributesDto? = null
)

interface TraccarRestService {
    @GET("api/devices")
    suspend fun getDevices(): List<TraccarDeviceDto>

    @GET("api/positions")
    suspend fun getPositions(@Query("deviceId") deviceId: Long? = null): List<TraccarPositionDto>
}

object TraccarClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun create(baseUrl: String, email: String, password: String): TraccarRestService {
        val normalizedUrl = baseUrl.trim().let { raw ->
            val withScheme = if (raw.startsWith("http://") || raw.startsWith("https://")) {
                raw
            } else {
                "https://$raw"
            }
            if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }

        val authHeader = Credentials.basic(email.trim(), password)
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Authorization", authHeader)
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TraccarRestService::class.java)
    }
}
