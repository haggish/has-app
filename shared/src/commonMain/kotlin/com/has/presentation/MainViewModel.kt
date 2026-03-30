package com.has.presentation

import com.has.data.DepartureRepository
import com.has.data.DepartureState
import com.has.data.RouteRepository
import com.has.domain.Departure
import com.has.domain.Route
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Shared ViewModel for the main departures screen.
 * Android uses it via Koin + lifecycle-viewmodel-compose.
 * iOS consumes StateFlow via SKIE (or KMMViewModel wrapper).
 */
class MainViewModel(
    private val routeRepo: RouteRepository,
    private val departureRepo: DepartureRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _routes = MutableStateFlow<List<Route>>(emptyList())
    val routes: StateFlow<List<Route>> = _routes.asStateFlow()

    val departures: StateFlow<Map<Long, DepartureState>> = departureRepo.departures

    /** Combined UI state — one item per route */
    val uiItems: StateFlow<List<RouteUiItem>> = combine(routes, departures) { rs, deps ->
        rs.map { route ->
            RouteUiItem(
                route       = route,
                departure   = (deps[route.id] as? DepartureState.Success)?.departure,
                isLoading   = deps[route.id] is DepartureState.Loading,
                hasError    = deps[route.id] is DepartureState.Error,
            )
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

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
