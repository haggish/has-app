package com.has.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StopDtoTest {
    @Test
    fun toDomain_fullStop_returnsStop() {
        val dto =
            StopDto(
                id = "900000001",
                name = "Alexanderplatz",
                location = LocationDto(latitude = 52.52, longitude = 13.41),
            )
        val stop = dto.toDomain()!!
        assertEquals("900000001", stop.id)
        assertEquals("Alexanderplatz", stop.name)
        assertEquals(52.52, stop.lat)
        assertEquals(13.41, stop.lng)
    }

    @Test
    fun toDomain_topLevelCoords_usedAsFallback() {
        // POIs / addresses have lat/lng at the top level, not nested in location
        val dto =
            StopDto(
                id = "poi:123",
                name = "Some POI",
                location = null,
                latitude = 52.48,
                longitude = 13.35,
            )
        val stop = dto.toDomain()!!
        assertEquals(52.48, stop.lat)
        assertEquals(13.35, stop.lng)
    }

    @Test
    fun toDomain_nestedCoordsPreferredOverTopLevel() {
        val dto =
            StopDto(
                id = "900000002",
                name = "Ostbahnhof",
                location = LocationDto(latitude = 52.51, longitude = 13.43),
                latitude = 0.0,
                longitude = 0.0,
            )
        val stop = dto.toDomain()!!
        assertEquals(52.51, stop.lat)
        assertEquals(13.43, stop.lng)
    }

    @Test
    fun toDomain_missingId_returnsNull() {
        val dto = StopDto(id = null, name = "Name", location = LocationDto(52.0, 13.0))
        assertNull(dto.toDomain())
    }

    @Test
    fun toDomain_missingName_returnsNull() {
        val dto = StopDto(id = "900000001", name = null, location = LocationDto(52.0, 13.0))
        assertNull(dto.toDomain())
    }

    @Test
    fun toDomain_missingAllCoords_returnsNull() {
        val dto = StopDto(id = "900000001", name = "Name", location = null)
        assertNull(dto.toDomain())
    }

    @Test
    fun toDomain_locationWithNullCoords_fallsBackToTopLevel() {
        val dto =
            StopDto(
                id = "900000001",
                name = "Name",
                location = LocationDto(latitude = null, longitude = null),
                latitude = 52.5,
                longitude = 13.4,
            )
        val stop = dto.toDomain()!!
        assertEquals(52.5, stop.lat)
    }

    @Test
    fun toDomain_locationWithNullCoordsAndNoTopLevel_returnsNull() {
        val dto =
            StopDto(
                id = "900000001",
                name = "Name",
                location = LocationDto(latitude = null, longitude = null),
            )
        assertNull(dto.toDomain())
    }
}
