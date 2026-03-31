package com.has.presentation

import com.has.data.DepartureRepository
import com.has.data.DepartureState
import com.has.data.RouteDataSource
import com.has.domain.Departure
import com.has.domain.Route
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Shared ViewModel for the main departures screen.
 * Android uses it via Koin + lifecycle-viewmodel-compose.
 * iOS consumes StateFlow via SKIE (or KMMViewModel wrapper).
 */
class MainViewModel(
    private val routeRepo: RouteDataSource,
    private val departureRepo: DepartureRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    private val _routes = MutableStateFlow<List<Route>>(emptyList())
    val routes: StateFlow<List<Route>> = _routes.asStateFlow()

    val departures: StateFlow<Map<Long, DepartureState>> = departureRepo.departures

    /** Combined UI state — one item per route */
    val uiItems: StateFlow<List<RouteUiItem>> =
        combine(routes, departures) { rs, deps ->
            rs.map { route ->
                RouteUiItem(
                    route = route,
                    departure = (deps[route.id] as? DepartureState.Success)?.departure,
                    isLoading = deps[route.id] is DepartureState.Loading,
                    hasError = deps[route.id] is DepartureState.Error,
                )
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        loadRoutes()
    }

    fun loadRoutes() {
        scope.launch {
            val rs = routeRepo.getAllRoutes()
            _routes.value = rs
            departureRepo.startAutoRefresh(rs)
        }
    }

    fun refreshAll() {
        scope.launch {
            _routes.value.forEach { departureRepo.refreshRoute(it) }
        }
    }

    fun refreshRoute(route: Route) {
        scope.launch { departureRepo.refreshRoute(route) }
    }

    fun onCleared() {
        departureRepo.stopAutoRefresh()
    }
}

data class RouteUiItem(
    val route: Route,
    val departure: Departure?,
    val isLoading: Boolean,
    val hasError: Boolean,
)
