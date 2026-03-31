package com.has.data

import com.has.Fixtures
import com.has.fakes.FakeBvgApi
import com.has.fakes.FakeRouteDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DepartureRepositoryTest {
    private lateinit var api: FakeBvgApi
    private lateinit var routeRepo: FakeRouteDataSource

    @BeforeTest
    fun setUp() {
        api = FakeBvgApi()
        routeRepo =
            FakeRouteDataSource().apply {
                routes += Fixtures.route1
                destStopIds[1L] = "900000002"
            }
    }

    // ── refreshRoute (no infinite loop — safe with any dispatcher) ────────────

    @Test
    fun initialState_isEmpty() {
        val repo =
            DepartureRepository(
                api,
                routeRepo,
                scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher()),
            )
        assertTrue(repo.departures.value.isEmpty())
    }

    @Test
    fun refreshRoute_apiReturnsResult_emitsSuccess() =
        runTest {
            val repo =
                DepartureRepository(
                    api,
                    routeRepo,
                    scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher()),
                )
            api.nextDepartureResult = Fixtures.departure(minutes = 7)

            repo.refreshRoute(Fixtures.route1)

            val state = repo.departures.value[1L]
            assertIs<DepartureState.Success>(state)
            assertEquals(7, state.departure.minutesUntilArrival)
        }

    @Test
    fun refreshRoute_apiReturnsNull_emitsEmpty() =
        runTest {
            val repo =
                DepartureRepository(
                    api,
                    routeRepo,
                    scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher()),
                )
            api.nextDepartureResult = null

            repo.refreshRoute(Fixtures.route1)

            assertIs<DepartureState.Empty>(repo.departures.value[1L])
        }

    @Test
    fun refreshRoute_apiThrows_emitsError() =
        runTest {
            val repo =
                DepartureRepository(
                    api,
                    routeRepo,
                    scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher()),
                )
            api.nextDepartureThrows = RuntimeException("Network error")

            repo.refreshRoute(Fixtures.route1)

            val state = repo.departures.value[1L]
            assertIs<DepartureState.Error>(state)
            assertEquals("Network error", state.message)
        }

    @Test
    fun refreshRoute_noDestStopId_doesNotEmitAnything() =
        runTest {
            val repo =
                DepartureRepository(
                    api,
                    routeRepo,
                    scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher()),
                )
            routeRepo.destStopIds.remove(1L)

            repo.refreshRoute(Fixtures.route1)

            assertTrue(repo.departures.value.isEmpty())
        }

    // ── startAutoRefresh / stopAutoRefresh ────────────────────────────────────
    // Uses UnconfinedTestDispatcher + backgroundScope so the infinite polling
    // loop runs eagerly during the test but is killed before runTest cleanup.

    @Test
    fun startAutoRefresh_fetchesImmediately() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = DepartureRepository(api, routeRepo, scope = backgroundScope)
            api.nextDepartureResult = Fixtures.departure()

            repo.startAutoRefresh(listOf(Fixtures.route1))
            // With UnconfinedTestDispatcher, fetchOne ran eagerly before delay(60s)

            assertIs<DepartureState.Success>(repo.departures.value[1L])
        }

    @Test
    fun startAutoRefresh_fetchesAgainAfter60Seconds() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = DepartureRepository(api, routeRepo, scope = backgroundScope)
            api.nextDepartureResult = Fixtures.departure(minutes = 5)

            repo.startAutoRefresh(listOf(Fixtures.route1))
            assertEquals(5, (repo.departures.value[1L] as DepartureState.Success).departure.minutesUntilArrival)

            // Advance past the 60-second delay → second poll iteration runs eagerly
            api.nextDepartureResult = Fixtures.departure(minutes = 99)
            advanceTimeBy(60_001L)

            val state = repo.departures.value[1L]
            assertIs<DepartureState.Success>(state)
            assertEquals(99, state.departure.minutesUntilArrival)
        }

    @Test
    fun stopAutoRefresh_preventsSubsequentPolling() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = DepartureRepository(api, routeRepo, scope = backgroundScope)
            api.nextDepartureResult = Fixtures.departure(minutes = 5)

            repo.startAutoRefresh(listOf(Fixtures.route1))
            repo.stopAutoRefresh()

            api.nextDepartureResult = Fixtures.departure(minutes = 42)
            advanceTimeBy(60_001L)

            val state = repo.departures.value[1L]
            assertIs<DepartureState.Success>(state)
            assertEquals(5, state.departure.minutesUntilArrival)
        }

    @Test
    fun startAutoRefresh_cancelsPreviousJob() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = DepartureRepository(api, routeRepo, scope = backgroundScope)
            api.nextDepartureResult = Fixtures.departure(minutes = 3)

            repo.startAutoRefresh(listOf(Fixtures.route1))
            repo.startAutoRefresh(listOf(Fixtures.route1)) // cancels first job

            assertIs<DepartureState.Success>(repo.departures.value[1L])
        }
}
