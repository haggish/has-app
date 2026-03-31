package com.has.api

import com.has.domain.Stop
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// ---------------------------------------------------------------------------
// Nominatim (OpenStreetMap geocoding) — free, no API key required.
// Usage policy: https://operations.osmfoundation.org/policies/nominatim/
//   • Max 1 request/second — enforced via debounce in the ViewModel
//   • Must identify the app via User-Agent header
// ---------------------------------------------------------------------------

private const val BASE = "https://nominatim.openstreetmap.org"

class NominatimClient : NominatimApi {
    private val http =
        HttpClient {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                    },
                )
            }
        }

    override suspend fun searchAddress(
        query: String,
        limit: Int,
    ): List<Stop> {
        val results: List<NominatimDto> =
            http
                .get("$BASE/search") {
                    parameter("q", query)
                    parameter("format", "json")
                    parameter("limit", limit)
                    parameter("countrycodes", "de") // restrict to Germany
                    parameter("addressdetails", 0)
                    header("User-Agent", "HAS-App/1.0 (transit app)")
                    header("Accept-Language", "de,en")
                }.body()
        return results.mapNotNull { it.toDomain() }
    }
}

@Serializable
internal data class NominatimDto(
    @SerialName("place_id") val placeId: Long? = null,
    @SerialName("display_name") val displayName: String? = null,
    val lat: String? = null,
    val lon: String? = null,
) {
    fun toDomain(): Stop? {
        val id = placeId?.toString() ?: return null
        val name = displayName?.let { shortenDisplayName(it) } ?: return null
        val lat = lat?.toDoubleOrNull() ?: return null
        val lng = lon?.toDoubleOrNull() ?: return null
        return Stop(id = "nominatim:$id", name = name, lat = lat, lng = lng)
    }

    // "Belziger Straße 35, Schöneberg, Tempelhof-Schöneberg, Berlin, …"
    // → "Belziger Straße 35, Schöneberg"
    fun shortenDisplayName(raw: String): String = raw.split(", ").take(2).joinToString(", ")
}
