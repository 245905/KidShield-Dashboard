package com.dominik.control.kidshield.dashboard.data.remote.api

import com.dominik.control.kidshield.dashboard.data.model.dto.MessageResponse
import com.dominik.control.kidshield.dashboard.data.model.dto.UsageStatsDto
import retrofit2.http.Body
import retrofit2.http.Path
import retrofit2.http.GET
import retrofit2.http.POST

interface UsageStatsApi {

    @POST("api/v1/usageStats")
    suspend fun uploadData(@Body data: List<UsageStatsDto>): MessageResponse

    @GET("api/v1/usageStats/date/{date}")
    suspend fun downloadDataByDate(@Path("date") date: String): List<UsageStatsDto>
}
