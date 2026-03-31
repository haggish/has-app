package com.has.presentation

import com.has.Fixtures
import com.has.data.DepartureRepository
import com.has.fakes.FakeBvgApi
import com.has.fakes.FakeRouteDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

/**
 * Uses UnconfinedTestDispatcher so eager-running backgroundScope coroutines
 * (loadRoutes, fetchOne, stateIn collection) all execute inline without
 * needing advanceUntilIdle(). The infinite polling loop lives in backgroundScope
 * and is killed automatically before runTest's cleanup phase.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var routeRepo: FakeRouteDataSource
    private lateinit var api: FakeBvgApi

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        routeRepo =
            FakeRouteDataSource().apply {
                routes += Fixtures.route1
                destStopIds[1L] = "900000002"
            }
        api =
            FakeBvgApi().apply {
                nextDepartureResult = Fixtures.departure()
            }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Builds vm + departureRepo tied to backgroundScope (auto-cancelled after test). */
    private fun runTestWithVm(block: suspend kotlinx.coroutines.test.TestScope.(vm: MainViewModel) -> Unit) =
        runTest(testDispatcher) {
            val departureRepo = DepartureRepository(api, routeRepo, scope = backgroundScope)
            val vm = MainViewModel(routeRepo, departureRepo, scope = backgroundScope)
            // With UnconfinedTestDispatcher, init{loadRoutes()} and startAutoRefresh already ran.
            block(vm)
        }

    @Test
    fun initialLoad_populatesRoutes() =
        runTestWithVm { vm ->
            assertEquals(listOf(Fixtures.route1), vm.routes.value)
        }

    @Test
    fun initialLoad_uiItemsHasOneItemPerRoute() =
        runTestWithVm { vm ->
            assertEquals(1, vm.uiItems.value.size)
            assertEquals(Fixtures.route1, vm.uiItems.value[0].route)
        }

    @Test
    fun afterDepartureRefresh_uiItemShowsDeparture() =
        runTestWithVm { vm ->
            val item = vm.uiItems.value[0]
            assertFalse(item.isLoading)
            assertFalse(item.hasError)
            assertEquals(Fixtures.departure().minutesUntilArrival, item.departure?.minutesUntilArrival)
        }

    @Test
    fun onApiError_uiItemHasError() =
        runTestWithVm { vm ->
            api.nextDepartureThrows = RuntimeException("timeout")
            vm.loadRoutes()
            assertTrue(vm.uiItems.value[0].hasError)
        }

    @Test
    fun onApiError_uiItemHasNoDeparture() =
        runTestWithVm { vm ->
            api.nextDepartureThrows = RuntimeException("timeout")
            vm.loadRoutes()
            assertNull(vm.uiItems.value[0].departure)
        }

    @Test
    fun refreshAll_updatesMinutesUntilArrival() =
        runTestWithVm { vm ->
            api.nextDepartureResult = Fixtures.departure(minutes = 12)
            vm.refreshAll()
            assertEquals(
                12,
                vm.uiItems.value[0]
                    .departure
                    ?.minutesUntilArrival,
            )
        }

    @Test
    fun refreshRoute_updatesResult() =
        runTestWithVm { vm ->
            api.nextDepartureResult = Fixtures.departure(minutes = 99)
            vm.refreshRoute(Fixtures.route1)
            assertEquals(
                99,
                vm.uiItems.value[0]
                    .departure
                    ?.minutesUntilArrival,
            )
        }

    @Test
    fun emptyRouteList_uiItemsIsEmpty() =
        runTestWithVm { vm ->
            routeRepo.routes.clear()
            vm.loadRoutes()
            assertTrue(vm.uiItems.value.isEmpty())
        }

    @Test
    fun multipleRoutes_uiItemsContainsAll() =
        runTestWithVm { vm ->
            routeRepo.routes += Fixtures.route1.copy(id = 2L, name = "Second")
            routeRepo.destStopIds[2L] = "900000003"
            vm.loadRoutes()
            assertEquals(2, vm.uiItems.value.size)
        }

    @Test
    fun uiItem_errorState_hasErrorFlagAndNoDeparture() =
        runTestWithVm { vm ->
            api.nextDepartureThrows = RuntimeException("fail")
            vm.loadRoutes()
            val item = vm.uiItems.value[0]
            assertTrue(item.hasError)
            assertNull(item.departure)
            assertFalse(item.isLoading)
        }

    @Test
    fun onClear_stopsAutoRefresh() =
        runTestWithVm { vm ->
            // Confirm initial fetch happened
            assertFalse(vm.uiItems.value.isEmpty())
            // After clearing, subsequent time advancement should not change state
            vm.onCleared()
            val stateBeforeAdvance =
                vm.uiItems.value[0]
                    .departure
                    ?.minutesUntilArrival
            api.nextDepartureResult = Fixtures.departure(minutes = 999)
            advanceTimeBy(60_001L)
            advanceUntilIdle()
            assertEquals(
                stateBeforeAdvance,
                vm.uiItems.value[0]
                    .departure
                    ?.minutesUntilArrival,
            )
        }
}
