package com.has.api

import com.has.domain.Departure
import com.has.domain.Stop

interface BvgApi {
    suspend fun findStopsNearby(
        lat: Double,
        lng: Double,
        results: Int = 20,
        distance: Int = 1200,
    ): List<Stop>

    suspend fun searchLocations(
        query: String,
        results: Int = 6,
    ): List<Stop>

    suspend fun searchStops(
        query: String,
        results: Int = 8,
    ): List<Stop>

    suspend fun nextDeparture(
        sourceStopId: String,
        destStopId: String,
        routeId: Long,
    ): Departure?
}
