package com.press.pdfeditor.profile.data.remote.api

import com.press.pdfeditor.profile.data.remote.dto.ProfileDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ProfileApi {

    @GET("profiles")
    suspend fun getAll(): List<ProfileDto>

    @GET("profiles/{id}")
    suspend fun getById(@Path("id") id: Long): ProfileDto

    @POST("profiles")
    suspend fun create(@Body body: ProfileDto): ProfileDto

    @PUT("profiles/{id}")
    suspend fun update(
        @Path("id") id: Long,
        @Body body: ProfileDto,
    ): ProfileDto

    @DELETE("profiles/{id}")
    suspend fun delete(@Path("id") id: Long)
}
