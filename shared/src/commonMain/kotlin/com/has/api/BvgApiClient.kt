package com.has.api

import com.has.domain.Departure
import com.has.domain.LineProduct
import com.has.domain.Stop
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// ---------------------------------------------------------------------------
// BVG REST v6  https://v6.bvg.transport.rest
// No API key required. Run by Jannis R, backed by HAFAS data.
// ---------------------------------------------------------------------------

private const val BASE = "https://v6.bvg.transport.rest"

class BvgApiClient : BvgApi {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    val http =
        HttpClient {
            install(ContentNegotiation) { json(json) }
            install(Logging) { level = LogLevel.NONE }
        }

    // -----------------------------------------------------------------------
    // 1. Find stops near a GPS location — used in the stop-picker map UI
    // -----------------------------------------------------------------------
    override suspend fun findStopsNearby(
        lat: Double,
        lng: Double,
        results: Int,
        distance: Int,
    ): List<Stop> {
        val dto: List<StopDto> =
            http
                .get("$BASE/locations/nearby") {
                    parameter("latitude", lat)
                    parameter("longitude", lng)
                    parameter("results", results)
                    parameter("distance", distance)
                    parameter("stops", true)
                    parameter("poi", false)
                    parameter("addresses", false)
                    parameter("linesOfStops", false)
                    parameter("language", "en")
                }.body()
        return dto.mapNotNull { it.toDomain() }
    }

    // -----------------------------------------------------------------------
    // 2. Search addresses/POIs by name — used for the source address field
    // -----------------------------------------------------------------------
    override suspend fun searchLocations(
        query: String,
        results: Int,
    ): List<Stop> {
        val dto: List<StopDto> =
            http
                .get("$BASE/locations") {
                    parameter("query", query)
                    parameter("results", results)
                    parameter("stops", true)
                    parameter("poi", true)
                    parameter("addresses", true)
                }.body()
        return dto.mapNotNull { it.toDomain() }
    }

    // -----------------------------------------------------------------------
    // 3. Search stops by name — used for the destination search field
    // -----------------------------------------------------------------------
    override suspend fun searchStops(
        query: String,
        results: Int,
    ): List<Stop> {
        val dto: List<StopDto> =
            http
                .get("$BASE/locations") {
                    parameter("query", query)
                    parameter("results", results)
                    parameter("stops", true)
                    parameter("poi", true)
                    parameter("addresses", true)
                }.body()
        return dto.mapNotNull { it.toDomain() }
    }

    // -----------------------------------------------------------------------
    // 3. Next departure from sourceStopId that eventually reaches destStopId
    //    Returns the single soonest departure.
    // -----------------------------------------------------------------------
    override suspend fun nextDeparture(
        sourceStopId: String,
        destStopId: String,
        routeId: Long,
    ): Departure? {
        val dto: JourneysDto =
            http
                .get("$BASE/journeys") {
                    parameter("from", sourceStopId)
                    parameter("to", destStopId)
                    parameter("results", 3)
                    parameter("stopovers", false)
                    parameter("language", "en")
                }.body()

        val firstJourney = dto.journeys.firstOrNull() ?: return null
        val firstLeg = firstJourney.legs.firstOrNull() ?: return null

        val departure = firstLeg.departure ?: firstLeg.plannedDeparture ?: return null
        val minutesAway = minutesFromNow(departure)
        val line = firstLeg.line ?: return null

        return Departure(
            routeId = routeId,
            lineName = line.name ?: "?",
            lineProduct = LineProduct.from(line.product),
            minutesUntilArrival = minutesAway.coerceAtLeast(0),
            direction = firstLeg.direction ?: "",
            isRealTime = firstLeg.departure != null,
        )
    }

    // -----------------------------------------------------------------------
    // Simple ISO-8601 minute difference (platform-specific, see expect/actual)
    // -----------------------------------------------------------------------
    private fun minutesFromNow(isoDateTime: String): Int = platformMinutesFromNow(isoDateTime)
}

// ---------------------------------------------------------------------------
// DTOs — Kotlinx Serialization
// ---------------------------------------------------------------------------

@Serializable
data class StopDto(
    val id: String? = null,
    val name: String? = null,
    val location: LocationDto? = null,
    val latitude: Double? = null, // POIs/addresses have coords at top level
    val longitude: Double? = null,
    val type: String? = null,
) {
    fun toDomain(): Stop? {
        val id = id ?: return null
        val name = name ?: return null
        val lat = location?.latitude ?: latitude ?: return null
        val lng = location?.longitude ?: longitude ?: return null
        return Stop(id = id, name = name, lat = lat, lng = lng)
    }
}

@Serializable
data class LocationDto(
    val latitude: Double? = null,
    val longitude: Double? = null,
)

@Serializable
data class JourneysDto(
    val journeys: List<JourneyDto> = emptyList(),
)

@Serializable
data class JourneyDto(
    val legs: List<LegDto> = emptyList(),
)

@Serializable
data class LegDto(
    val departure: String? = null, // realtime ISO datetime
    @SerialName("plannedDeparture")
    val plannedDeparture: String? = null, // scheduled ISO datetime
    val direction: String? = null,
    val line: LineDto? = null,
)

@Serializable
data class LineDto(
    val name: String? = null,
    val product: String? = null, // "bus", "suburban", "subway", "tram"
    val mode: String? = null,
)

// ---------------------------------------------------------------------------
// expect/actual — date parsing is platform-specific
// ---------------------------------------------------------------------------
expect fun platformMinutesFromNow(isoDateTime: String): Int
