package com.has.data

import com.has.api.BvgApi
import com.has.domain.Departure
import com.has.domain.Route
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Fetches live BVG departure data for a list of routes.
 *
 * Exposes a [StateFlow] that auto-refreshes every 60 seconds.
 * Individual routes can be refreshed on demand via [refreshRoute].
 */
class DepartureRepository(
    private val api: BvgApi,
    private val routeRepo: RouteDataSource,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _departures = MutableStateFlow<Map<Long, DepartureState>>(emptyMap())
    val departures: StateFlow<Map<Long, DepartureState>> = _departures.asStateFlow()

    private var autoRefreshJob: Job? = null

    /**
     * Start polling. Call once on app launch / screen entry.
     * Fetches immediately, then every 60 seconds.
     */
    fun startAutoRefresh(routes: List<Route>) {
        autoRefreshJob?.cancel()
        autoRefreshJob =
            scope.launch {
                while (isActive) {
                    fetchAll(routes)
                    delay(60_000L)
                }
            }
    }

    fun stopAutoRefresh() {
        autoRefreshJob?.cancel()
    }

    /** Refresh a single route immediately (user pressed the refresh button). */
    suspend fun refreshRoute(route: Route) {
        fetchOne(route)
    }

    private suspend fun fetchAll(routes: List<Route>) {
        routes.forEach { fetchOne(it) }
    }

    private suspend fun fetchOne(route: Route) {
        val destStopId = routeRepo.getDestStopId(route.id) ?: return

        _departures.update { current ->
            current + (route.id to DepartureState.Loading)
        }

        try {
            val departure =
                api.nextDeparture(
                    sourceStopId = route.sourceStop.id,
                    destStopId = destStopId,
                    routeId = route.id,
                )
            _departures.update { current ->
                current + (
                    route.id to
                        if (departure != null) {
                            DepartureState.Success(departure)
                        } else {
                            DepartureState.Empty
                        }
                )
            }
        } catch (e: Exception) {
            _departures.update { current ->
                current + (route.id to DepartureState.Error(e.message ?: "Unknown error"))
            }
        }
    }
}

sealed interface DepartureState {
    data object Loading : DepartureState

    data object Empty : DepartureState

    data class Success(
        val departure: Departure,
    ) : DepartureState

    data class Error(
        val message: String,
    ) : DepartureState
}
