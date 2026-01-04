package com.example.talabat.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// --- Data Models ---
data class DirectionsResponse(
    val routes: List<Route>
)

data class Route(
    val legs: List<Leg>
)

data class Leg(
    val distance: Distance,
    val duration: Duration
)

data class Distance(
    val text: String,
    @SerializedName("value") val valueMeters: Int // Value in meters
)

data class Duration(
    val text: String,
    @SerializedName("value") val valueSeconds: Int
)

// --- Retrofit Interface ---
interface GoogleMapsApi {
    @GET("maps/api/directions/json")
    suspend fun getDirections(
        @Query("origin") origin: String, // "lat,lng"
        @Query("destination") destination: String, // "lat,lng"
        @Query("key") apiKey: String
    ): DirectionsResponse
}

// --- Service Object ---
object GoogleMapsService {
    private const val BASE_URL = "https://maps.googleapis.com/"

    val api: GoogleMapsApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GoogleMapsApi::class.java)
    }
}
