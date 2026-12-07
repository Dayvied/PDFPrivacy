package com.press.pdfeditor.user.data.remote.api

import com.press.pdfeditor.user.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface UserApi {

    @GET("users")
    suspend fun getAll(): List<UserDto>

    @GET("users/{id}")
    suspend fun getById(@Path("id") id: Long): UserDto

    @POST("users")
    suspend fun create(@Body body: UserDto): UserDto

    @PUT("users/{id}")
    suspend fun update(
        @Path("id") id: Long,
        @Body body: UserDto,
    ): UserDto

    @DELETE("users/{id}")
    suspend fun delete(@Path("id") id: Long)
}
