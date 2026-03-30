package com.has.api

import platform.Foundation.NSDate
import platform.Foundation.NSISO8601DateFormatter
import platform.Foundation.timeIntervalSinceNow
import kotlin.math.roundToInt

actual fun platformMinutesFromNow(isoDateTime: String): Int {
    return try {
        val formatter = NSISO8601DateFormatter()
        val date: NSDate = formatter.dateFromString(isoDateTime) ?: return -1
        // timeIntervalSinceNow is negative if in the future, so negate and convert to minutes
        val seconds = -date.timeIntervalSinceNow
        (seconds / 60.0).roundToInt()
    } catch (e: Exception) {
        -1
    }
}
