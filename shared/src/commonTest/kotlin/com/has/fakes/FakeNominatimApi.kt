package com.has.fakes

import com.has.api.NominatimApi
import com.has.domain.Stop

class FakeNominatimApi : NominatimApi {
    var result: List<Stop> = emptyList()
    var callCount = 0

    override suspend fun searchAddress(
        query: String,
        limit: Int,
    ): List<Stop> {
        callCount++
        return result
    }
}
