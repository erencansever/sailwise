package dev.erencansever.sailwise.data.remote

import dev.erencansever.sailwise.data.remote.dto.RouteDto
import dev.erencansever.sailwise.data.remote.dto.StatusFeedDto
import retrofit2.http.GET

interface SailwiseApi {
    @GET("routes.json")
    suspend fun getRoutes(): List<RouteDto>

    @GET("status.json")
    suspend fun getStatus(): StatusFeedDto
}
