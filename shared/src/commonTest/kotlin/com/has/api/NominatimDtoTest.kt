package com.has.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NominatimDtoTest {
    @Test
    fun toDomain_validDto_returnsStop() {
        val dto =
            NominatimDto(
                placeId = 123456L,
                displayName = "Belziger Straße 35, Schöneberg, Tempelhof-Schöneberg, Berlin",
                lat = "52.4878",
                lon = "13.3504",
            )
        val stop = dto.toDomain()!!
        assertEquals("nominatim:123456", stop.id)
        assertEquals(52.4878, stop.lat, absoluteTolerance = 0.0001)
        assertEquals(13.3504, stop.lng, absoluteTolerance = 0.0001)
    }

    @Test
    fun toDomain_displayNameShortened_toTwoParts() {
        val dto =
            NominatimDto(
                placeId = 1L,
                displayName = "A, B, C, D, E",
                lat = "52.0",
                lon = "13.0",
            )
        assertEquals("A, B", dto.toDomain()!!.name)
    }

    @Test
    fun toDomain_displayNameOneSegment_keepsFull() {
        val dto = NominatimDto(placeId = 1L, displayName = "Berlin", lat = "52.0", lon = "13.0")
        assertEquals("Berlin", dto.toDomain()!!.name)
    }

    @Test
    fun toDomain_displayNameTwoSegments_keepsBoth() {
        val dto = NominatimDto(placeId = 1L, displayName = "Schöneberg, Berlin", lat = "52.0", lon = "13.0")
        assertEquals("Schöneberg, Berlin", dto.toDomain()!!.name)
    }

    @Test
    fun toDomain_missingPlaceId_returnsNull() {
        val dto = NominatimDto(placeId = null, displayName = "Berlin", lat = "52.0", lon = "13.0")
        assertNull(dto.toDomain())
    }

    @Test
    fun toDomain_missingDisplayName_returnsNull() {
        val dto = NominatimDto(placeId = 1L, displayName = null, lat = "52.0", lon = "13.0")
        assertNull(dto.toDomain())
    }

    @Test
    fun toDomain_invalidLat_returnsNull() {
        val dto = NominatimDto(placeId = 1L, displayName = "Berlin", lat = "not-a-number", lon = "13.0")
        assertNull(dto.toDomain())
    }

    @Test
    fun toDomain_missingLon_returnsNull() {
        val dto = NominatimDto(placeId = 1L, displayName = "Berlin", lat = "52.0", lon = null)
        assertNull(dto.toDomain())
    }

    @Test
    fun toDomain_idPrefixedWithNominatim() {
        val dto = NominatimDto(placeId = 999L, displayName = "X", lat = "1.0", lon = "1.0")
        assertTrue(dto.toDomain()!!.id.startsWith("nominatim:"))
    }
}
