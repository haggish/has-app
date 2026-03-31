package com.has.data

import com.has.domain.Route
import com.has.domain.Stop

interface RouteDataSource {
    suspend fun getAllRoutes(): List<Route>

    suspend fun insertRoute(
        name: String,
        sourceStop: Stop,
        destinationName: String,
        destinationLat: Double,
        destinationLng: Double,
        destStopId: String = "",
    )

    suspend fun updateRoute(
        id: Long,
        name: String,
        sourceStop: Stop,
        destinationName: String,
        destinationLat: Double,
        destinationLng: Double,
        destStopId: String = "",
    )

    suspend fun deleteRoute(id: Long)

    suspend fun getDestStopId(routeId: Long): String?
}
