package com.example.data

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface PrayerTimesApi {
    @GET("calendarByCity/{year}/{month}")
    suspend fun getCalendarByCity(
        @Path("year") year: Int,
        @Path("month") month: Int,
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int
    ): AladhanCalendarResponse

    companion object {
        const val BASE_URL = "https://api.aladhan.com/v1/"
    }
}
