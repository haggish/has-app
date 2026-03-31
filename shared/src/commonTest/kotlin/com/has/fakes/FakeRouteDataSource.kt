package com.has.fakes

import com.has.data.RouteDataSource
import com.has.domain.Route
import com.has.domain.Stop

class FakeRouteDataSource : RouteDataSource {
    val routes = mutableListOf<Route>()
    val destStopIds = mutableMapOf<Long, String>()
    var insertCallCount = 0
    var deleteCallCount = 0

    private var nextId = 1L

    override suspend fun getAllRoutes(): List<Route> = routes.toList()

    override suspend fun insertRoute(
        name: String,
        sourceStop: Stop,
        destinationName: String,
        destinationLat: Double,
        destinationLng: Double,
        destStopId: String,
    ) {
        insertCallCount++
        val id = nextId++
        routes += Route(id, name, sourceStop, destinationName, destinationLat, destinationLng)
        destStopIds[id] = destStopId
    }

    override suspend fun updateRoute(
        id: Long,
        name: String,
        sourceStop: Stop,
        destinationName: String,
        destinationLat: Double,
        destinationLng: Double,
        destStopId: String,
    ) {
        val idx = routes.indexOfFirst { it.id == id }
        if (idx >= 0) routes[idx] = Route(id, name, sourceStop, destinationName, destinationLat, destinationLng)
        destStopIds[id] = destStopId
    }

    override suspend fun deleteRoute(id: Long) {
        deleteCallCount++
        routes.removeAll { it.id == id }
        destStopIds.remove(id)
    }

    override suspend fun getDestStopId(routeId: Long): String? = destStopIds[routeId]
}
