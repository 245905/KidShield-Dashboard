package com.dominik.control.kidshield.dashboard.data.remote.api

import com.dominik.control.kidshield.dashboard.data.model.dto.HourlyStatsDto
import com.dominik.control.kidshield.dashboard.data.model.dto.MessageResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface HourlyStatsApi {

    @POST("api/v1/hourlyStats")
    suspend fun uploadData(@Body data: List<HourlyStatsDto>): MessageResponse

    @GET("api/v1/hourlyStats/date/{date}")
    suspend fun downloadDataByDate(@Path("date") date: String): List<HourlyStatsDto>
}
