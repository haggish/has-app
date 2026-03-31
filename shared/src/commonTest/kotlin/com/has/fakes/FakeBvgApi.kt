package com.has.fakes

import com.has.api.BvgApi
import com.has.domain.Departure
import com.has.domain.Stop

class FakeBvgApi : BvgApi {
    var nearbyStopsResult: List<Stop> = emptyList()
    var searchResult: List<Stop> = emptyList()
    var nextDepartureResult: Departure? = null
    var nextDepartureThrows: Exception? = null
    var findStopsNearbyThrows: Exception? = null
    var findStopsNearbyCallCount = 0

    override suspend fun findStopsNearby(
        lat: Double,
        lng: Double,
        results: Int,
        distance: Int,
    ): List<Stop> {
        findStopsNearbyCallCount++
        findStopsNearbyThrows?.let { throw it }
        return nearbyStopsResult
    }

    override suspend fun searchLocations(
        query: String,
        results: Int,
    ): List<Stop> = searchResult

    override suspend fun searchStops(
        query: String,
        results: Int,
    ): List<Stop> = searchResult

    override suspend fun nextDeparture(
        sourceStopId: String,
        destStopId: String,
        routeId: Long,
    ): Departure? {
        nextDepartureThrows?.let { throw it }
        return nextDepartureResult
    }
}
