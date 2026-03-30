package com.has.api

import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

actual fun platformMinutesFromNow(isoDateTime: String): Int {
    return try {
        val departure = OffsetDateTime.parse(isoDateTime)
        val now = OffsetDateTime.now()
        ChronoUnit.MINUTES.between(now, departure).toInt()
    } catch (e: Exception) {
        -1
    }
}
