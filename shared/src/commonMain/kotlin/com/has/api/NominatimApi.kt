package com.has.api

import com.has.domain.Stop

interface NominatimApi {
    suspend fun searchAddress(
        query: String,
        limit: Int = 6,
    ): List<Stop>
}
