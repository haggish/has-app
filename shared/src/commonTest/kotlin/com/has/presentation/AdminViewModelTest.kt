package com.has.presentation

import com.has.Fixtures
import com.has.fakes.FakeBvgApi
import com.has.fakes.FakeNominatimApi
import com.has.fakes.FakeRouteDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var routeRepo: FakeRouteDataSource
    private lateinit var api: FakeBvgApi
    private lateinit var nominatim: FakeNominatimApi
    private lateinit var vm: AdminViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        routeRepo = FakeRouteDataSource()
        api = FakeBvgApi()
        nominatim = FakeNominatimApi()
        vm =
            AdminViewModel(
                routeRepo = routeRepo,
                api = api,
                nominatim = nominatim,
                scope = CoroutineScope(SupervisorJob() + testDispatcher),
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- initial state ---

    @Test
    fun initialState_routesIsEmpty() =
        runTest(testDispatcher) {
            advanceUntilIdle()
            assertTrue(vm.routes.value.isEmpty())
        }

    @Test
    fun initialState_isBusyIsFalse() {
        assertFalse(vm.isBusy.value)
    }

    @Test
    fun initialState_nearbyErrorIsNull() {
        assertNull(vm.nearbyError.value)
    }

    // --- loadNearbyStops ---

    @Test
    fun loadNearbyStops_success_populatesNearbyStops() =
        runTest(testDispatcher) {
            api.nearbyStopsResult = listOf(Fixtures.stopA, Fixtures.stopB)

            vm.loadNearbyStops(52.52, 13.41)
            advanceUntilIdle()

            assertEquals(listOf(Fixtures.stopA, Fixtures.stopB), vm.nearbyStops.value)
            assertFalse(vm.isBusy.value)
            assertNull(vm.nearbyError.value)
        }

    @Test
    fun loadNearbyStops_apiThrows_setsNearbyError() =
        runTest(testDispatcher) {
            api.findStopsNearbyThrows = RuntimeException("GPS unavailable")

            vm.loadNearbyStops(0.0, 0.0)
            advanceUntilIdle()

            assertEquals("GPS unavailable", vm.nearbyError.value)
            assertFalse(vm.isBusy.value)
            assertTrue(vm.nearbyStops.value.isEmpty())
        }

    @Test
    fun loadNearbyStops_apiThrows_clearsNearbyErrorOnRetry() =
        runTest(testDispatcher) {
            api.findStopsNearbyThrows = RuntimeException("GPS unavailable")
            vm.loadNearbyStops(0.0, 0.0)
            advanceUntilIdle()
            assertEquals("GPS unavailable", vm.nearbyError.value)

            api.findStopsNearbyThrows = null
            api.nearbyStopsResult = listOf(Fixtures.stopA)
            vm.loadNearbyStops(52.52, 13.41)
            advanceUntilIdle()

            assertNull(vm.nearbyError.value)
        }

    // --- searchSourceLocation (debounce) ---

    @Test
    fun searchSourceLocation_shortQuery_doesNotCallNominatim() =
        runTest(testDispatcher) {
            vm.searchSourceLocation("B")
            advanceUntilIdle()

            assertEquals(0, nominatim.callCount)
            assertTrue(vm.sourceLocationResults.value.isEmpty())
        }

    @Test
    fun searchSourceLocation_emptyQuery_clearsResults() =
        runTest(testDispatcher) {
            // Seed some results first
            nominatim.result = listOf(Fixtures.stopA)
            vm.searchSourceLocation("Bel")
            advanceUntilIdle()
            assertEquals(1, vm.sourceLocationResults.value.size)

            // Empty query should clear immediately
            vm.searchSourceLocation("")
            assertEquals(0, vm.sourceLocationResults.value.size)
        }

    @Test
    fun searchSourceLocation_validQuery_debounces300ms() =
        runTest(testDispatcher) {
            nominatim.result = listOf(Fixtures.stopA)

            vm.searchSourceLocation("Belziger")
            advanceTimeBy(299)
            assertEquals(0, nominatim.callCount)

            advanceTimeBy(1)
            advanceUntilIdle()

            assertEquals(1, nominatim.callCount)
            assertEquals(listOf(Fixtures.stopA), vm.sourceLocationResults.value)
        }

    @Test
    fun searchSourceLocation_rapidInput_onlyLastQueryFires() =
        runTest(testDispatcher) {
            nominatim.result = listOf(Fixtures.stopB)

            vm.searchSourceLocation("Be")
            advanceTimeBy(100)
            vm.searchSourceLocation("Bel")
            advanceTimeBy(100)
            vm.searchSourceLocation("Belz")
            advanceUntilIdle()

            assertEquals(1, nominatim.callCount)
        }

    // --- searchDestination (debounce) ---

    @Test
    fun searchDestination_shortQuery_doesNotCallNominatim() =
        runTest(testDispatcher) {
            vm.searchDestination("S")
            advanceUntilIdle()

            assertEquals(0, nominatim.callCount)
        }

    @Test
    fun searchDestination_validQuery_returnsResults() =
        runTest(testDispatcher) {
            nominatim.result = listOf(Fixtures.stopB)

            vm.searchDestination("Schule")
            advanceUntilIdle()

            assertEquals(listOf(Fixtures.stopB), vm.destLocationResults.value)
        }

    @Test
    fun searchDestination_rapidInput_onlyLastQueryFires() =
        runTest(testDispatcher) {
            nominatim.result = listOf(Fixtures.stopA)

            vm.searchDestination("Sc")
            advanceTimeBy(100)
            vm.searchDestination("Sch")
            advanceTimeBy(100)
            vm.searchDestination("Schu")
            advanceUntilIdle()

            assertEquals(1, nominatim.callCount)
        }

    // --- addRoute ---

    @Test
    fun addRoute_insertsRouteAndRefreshesList() =
        runTest(testDispatcher) {
            api.nearbyStopsResult = listOf(Fixtures.stopB)

            vm.addRoute("Home → Work", Fixtures.stopA, "Office", 52.50, 13.44)
            advanceUntilIdle()

            assertEquals(1, routeRepo.insertCallCount)
            assertEquals(1, vm.routes.value.size)
            assertEquals("Home → Work", vm.routes.value[0].name)
        }

    @Test
    fun addRoute_storesNearestStopAsDestStopId() =
        runTest(testDispatcher) {
            api.nearbyStopsResult = listOf(Fixtures.stopB)

            vm.addRoute("Route", Fixtures.stopA, "Office", 52.50, 13.44)
            advanceUntilIdle()

            val id = vm.routes.value[0].id
            assertEquals(Fixtures.stopB.id, routeRepo.destStopIds[id])
        }

    @Test
    fun addRoute_noNearestStop_storesEmptyDestStopId() =
        runTest(testDispatcher) {
            api.nearbyStopsResult = emptyList()

            vm.addRoute("Route", Fixtures.stopA, "Office", 52.50, 13.44)
            advanceUntilIdle()

            val id = vm.routes.value[0].id
            assertEquals("", routeRepo.destStopIds[id])
        }

    // --- deleteRoute ---

    @Test
    fun deleteRoute_removesRouteFromList() =
        runTest(testDispatcher) {
            routeRepo.routes += Fixtures.route1
            vm.loadRoutes()
            advanceUntilIdle()
            assertEquals(1, vm.routes.value.size)

            vm.deleteRoute(1L)
            advanceUntilIdle()

            assertTrue(vm.routes.value.isEmpty())
            assertEquals(1, routeRepo.deleteCallCount)
        }

    // --- updateRoute ---

    @Test
    fun updateRoute_changesNameInList() =
        runTest(testDispatcher) {
            routeRepo.routes += Fixtures.route1
            routeRepo.destStopIds[1L] = Fixtures.stopB.id
            vm.loadRoutes()
            advanceUntilIdle()

            api.nearbyStopsResult = listOf(Fixtures.stopB)
            vm.updateRoute(1L, "Updated Name", Fixtures.stopA, "New Dest", 52.51, 13.43)
            advanceUntilIdle()

            assertEquals("Updated Name", vm.routes.value[0].name)
        }

    // --- loadRoutes ---

    @Test
    fun loadRoutes_reflectsCurrentRepoState() =
        runTest(testDispatcher) {
            routeRepo.routes += Fixtures.route1
            vm.loadRoutes()
            advanceUntilIdle()

            assertEquals(1, vm.routes.value.size)
            assertEquals(Fixtures.route1.name, vm.routes.value[0].name)
        }
}
