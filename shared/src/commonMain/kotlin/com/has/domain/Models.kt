package com.has.domain

/**
 * A saved route configured by the user.
 * Source is always a traffic stop; destination can be any place.
 */
data class Route(
    val id: Long,
    val name: String,
    val sourceStop: Stop,
    val destinationName: String,
    val destinationLat: Double,
    val destinationLng: Double,
)

/**
 * A BVG traffic stop (bus / tram / train).
 */
data class Stop(
    val id: String, // BVG stop ID, e.g. "900000044201"
    val name: String,
    val lat: Double,
    val lng: Double,
)

/**
 * The next departure from a route's source stop heading towards the destination.
 */
data class Departure(
    val routeId: Long,
    val lineName: String, // e.g. "M85", "S1"
    val lineProduct: LineProduct, // BUS / SUBURBAN / SUBWAY / TRAM / FERRY
    val minutesUntilArrival: Int, // minutes until vehicle reaches source stop
    val direction: String, // headsign, e.g. "Britz"
    val isRealTime: Boolean, // false = scheduled only
)

enum class LineProduct {
    BUS,
    SUBURBAN,
    SUBWAY,
    TRAM,
    FERRY,
    REGIONAL,
    UNKNOWN,
    ;

    companion object {
        fun from(raw: String?) =
            when (raw?.uppercase()) {
                "BUS" -> BUS
                "SUBURBAN" -> SUBURBAN
                "SUBWAY" -> SUBWAY
                "TRAM" -> TRAM
                "FERRY" -> FERRY
                "REGIONAL" -> REGIONAL
                else -> UNKNOWN
            }
    }
}
