package com.has.presentation

import com.has.api.BvgApi
import com.has.api.NominatimApi
import com.has.data.RouteDataSource
import com.has.domain.Route
import com.has.domain.Stop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminViewModel(
    private val routeRepo: RouteDataSource,
    private val api: BvgApi,
    private val nominatim: NominatimApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    private val _routes = MutableStateFlow<List<Route>>(emptyList())
    val routes: StateFlow<List<Route>> = _routes.asStateFlow()

    // Stop-picker state
    private val _nearbyStops = MutableStateFlow<List<Stop>>(emptyList())
    val nearbyStops: StateFlow<List<Stop>> = _nearbyStops.asStateFlow()

    private val _sourceLocationResults = MutableStateFlow<List<Stop>>(emptyList())
    val sourceLocationResults: StateFlow<List<Stop>> = _sourceLocationResults.asStateFlow()

    private val _destLocationResults = MutableStateFlow<List<Stop>>(emptyList())
    val destLocationResults: StateFlow<List<Stop>> = _destLocationResults.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _nearbyError = MutableStateFlow<String?>(null)
    val nearbyError: StateFlow<String?> = _nearbyError.asStateFlow()

    init {
        loadRoutes()
    }

    fun loadRoutes() {
        scope.launch { _routes.value = routeRepo.getAllRoutes() }
    }

    /** Load stops near the user's current GPS location for the source stop picker. */
    fun loadNearbyStops(
        lat: Double,
        lng: Double,
    ) {
        scope.launch {
            _isBusy.value = true
            _nearbyError.value = null
            try {
                _nearbyStops.value = api.findStopsNearby(lat, lng)
            } catch (
                e: Exception,
            ) {
                _nearbyError.value = e.message ?: e::class.simpleName
            } finally {
                _isBusy.value = false
            }
        }
    }

    private var sourceSearchJob: Job? = null

    /** Search addresses via Nominatim for the source location picker. */
    fun searchSourceLocation(query: String) {
        sourceSearchJob?.cancel()
        if (query.length < 2) {
            _sourceLocationResults.value = emptyList()
            return
        }
        sourceSearchJob =
            scope.launch {
                delay(300) // debounce — Nominatim allows max 1 req/s
                try {
                    _sourceLocationResults.value = nominatim.searchAddress(query)
                } catch (_: Exception) {
                }
            }
    }

    private var destSearchJob: Job? = null

    /** Search addresses via Nominatim for the destination location picker. */
    fun searchDestination(query: String) {
        destSearchJob?.cancel()
        if (query.length < 2) {
            _destLocationResults.value = emptyList()
            return
        }
        destSearchJob =
            scope.launch {
                delay(300)
                try {
                    _destLocationResults.value = nominatim.searchAddress(query)
                } catch (_: Exception) {
                }
            }
    }

    fun addRoute(
        name: String,
        sourceStop: Stop,
        destinationName: String,
        destLat: Double,
        destLng: Double,
    ) {
        scope.launch {
            val nearestStop = api.findStopsNearby(destLat, destLng, results = 1).firstOrNull()
            routeRepo.insertRoute(
                name = name,
                sourceStop = sourceStop,
                destinationName = destinationName,
                destinationLat = destLat,
                destinationLng = destLng,
                destStopId = nearestStop?.id ?: "",
            )
            loadRoutes()
        }
    }

    fun updateRoute(
        id: Long,
        name: String,
        sourceStop: Stop,
        destinationName: String,
        destLat: Double,
        destLng: Double,
    ) {
        scope.launch {
            val nearestStop = api.findStopsNearby(destLat, destLng, results = 1).firstOrNull()
            routeRepo.updateRoute(
                id = id,
                name = name,
                sourceStop = sourceStop,
                destinationName = destinationName,
                destinationLat = destLat,
                destinationLng = destLng,
                destStopId = nearestStop?.id ?: "",
            )
            loadRoutes()
        }
    }

    fun deleteRoute(id: Long) {
        scope.launch {
            routeRepo.deleteRoute(id)
            loadRoutes()
        }
    }
}
