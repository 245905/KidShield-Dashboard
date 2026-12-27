package com.dominik.control.kidshield.dashboard.data.remote.api

import com.dominik.control.kidshield.dashboard.data.model.dto.MessageResponse
import com.dominik.control.kidshield.dashboard.data.model.dto.SigMotionDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface SigMotionApi {
    @POST("api/v1/sigMotion")
    suspend fun uploadData(@Body data: List<SigMotionDto>): MessageResponse;

    @GET("api/v1/sigMotion")
    suspend fun downloadData(): List<SigMotionDto>;

    @GET("api/v1/sigMotion/time/{time}")
    suspend fun downloadRecentData(@Path("time") date: String): List<SigMotionDto>
}
