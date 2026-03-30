package com.has.data

import com.has.data.db.HasDatabase
import com.has.domain.Route
import com.has.domain.Stop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/**
 * Persists and retrieves user-configured [Route]s using SQLDelight.
 */
class RouteRepository(private val db: HasDatabase) {

    private val queries get() = db.hasDatabaseQueries

    suspend fun getAllRoutes(): List<Route> = withContext(Dispatchers.IO) {
        queries.selectAll().executeAsList().map { row ->
            Route(
                id               = row.id,
                name             = row.name,
                sourceStop       = Stop(
                    id   = row.source_stop_id,
                    name = row.source_stop_name,
                    lat  = row.source_stop_lat,
                    lng  = row.source_stop_lng,
                ),
                destinationName  = row.destination_name,
                destinationLat   = row.destination_lat,
                destinationLng   = row.destination_lng,
            )
        }
    }

    suspend fun insertRoute(
        name: String,
        sourceStop: Stop,
        destinationName: String,
        destinationLat: Double,
        destinationLng: Double,
        destStopId: String = "",
    ): Unit = withContext(Dispatchers.IO) {
        queries.insertRoute(
            name             = name,
            source_stop_id   = sourceStop.id,
            source_stop_name = sourceStop.name,
            source_stop_lat  = sourceStop.lat,
            source_stop_lng  = sourceStop.lng,
            destination_name = destinationName,
            destination_lat  = destinationLat,
            destination_lng  = destinationLng,
            dest_stop_id     = destStopId,
        )
    }

    suspend fun updateRoute(
        id: Long,
        name: String,
        sourceStop: Stop,
        destinationName: String,
        destinationLat: Double,
        destinationLng: Double,
        destStopId: String = "",
    ): Unit = withContext(Dispatchers.IO) {
        queries.updateRoute(
            name             = name,
            source_stop_id   = sourceStop.id,
            source_stop_name = sourceStop.name,
            source_stop_lat  = sourceStop.lat,
            source_stop_lng  = sourceStop.lng,
            destination_name = destinationName,
            destination_lat  = destinationLat,
            destination_lng  = destinationLng,
            dest_stop_id     = destStopId,
            id               = id,
        )
    }

    suspend fun deleteRoute(id: Long): Unit = withContext(Dispatchers.IO) {
        queries.deleteRoute(id)
    }

    /**
     * Returns the BVG stop ID stored for a route's destination.
     * Used when calling the BVG journeys endpoint.
     */
    suspend fun getDestStopId(routeId: Long): String? = withContext(Dispatchers.IO) {
        queries.selectById(routeId).executeAsOneOrNull()?.dest_stop_id
    }
}
