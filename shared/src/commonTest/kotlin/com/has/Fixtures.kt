package com.has

import com.has.domain.Departure
import com.has.domain.LineProduct
import com.has.domain.Route
import com.has.domain.Stop

object Fixtures {
    val stopA = Stop(id = "900000001", name = "Alexanderplatz", lat = 52.5200, lng = 13.4050)
    val stopB = Stop(id = "900000002", name = "Ostbahnhof", lat = 52.5100, lng = 13.4345)

    val route1 =
        Route(
            id = 1L,
            name = "Home → Work",
            sourceStop = stopA,
            destinationName = "Office",
            destinationLat = 52.5000,
            destinationLng = 13.4400,
        )

    fun departure(
        routeId: Long = 1L,
        minutes: Int = 5,
    ) = Departure(
        routeId = routeId,
        lineName = "U2",
        lineProduct = LineProduct.SUBWAY,
        minutesUntilArrival = minutes,
        direction = "Ruhleben",
        isRealTime = true,
    )
}
