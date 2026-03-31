package com.has.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.has.Fixtures
import com.has.data.db.HasDatabase
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for [RouteRepository] using a real in-memory SQLite database.
 * These run on JVM only (no Android emulator or iOS simulator required).
 */
class RouteRepositoryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repo: RouteRepository

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HasDatabase.Schema.create(driver)
        repo = RouteRepository(HasDatabase(driver))
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun getAllRoutes_emptyDb_returnsEmptyList() =
        runTest {
            assertTrue(repo.getAllRoutes().isEmpty())
        }

    @Test
    fun insertRoute_thenGetAll_returnsInsertedRoute() =
        runTest {
            repo.insertRoute(
                name = "Home → Work",
                sourceStop = Fixtures.stopA,
                destinationName = "Office",
                destinationLat = 52.50,
                destinationLng = 13.44,
                destStopId = Fixtures.stopB.id,
            )

            val routes = repo.getAllRoutes()
            assertEquals(1, routes.size)
            val route = routes[0]
            assertEquals("Home → Work", route.name)
            assertEquals(Fixtures.stopA, route.sourceStop)
            assertEquals("Office", route.destinationName)
            assertEquals(52.50, route.destinationLat)
            assertEquals(13.44, route.destinationLng)
        }

    @Test
    fun insertMultipleRoutes_getAllRoutes_returnsAll() =
        runTest {
            repeat(3) { i ->
                repo.insertRoute("Route $i", Fixtures.stopA, "Dest $i", 52.50 + i, 13.44)
            }

            val routes = repo.getAllRoutes()
            assertEquals(3, routes.size)
            assertEquals("Route 0", routes[0].name)
            assertEquals("Route 1", routes[1].name)
            assertEquals("Route 2", routes[2].name)
        }

    @Test
    fun deleteRoute_removesOnlyTargetRoute() =
        runTest {
            repo.insertRoute("Keep", Fixtures.stopA, "Dest", 52.50, 13.44)
            repo.insertRoute("Delete", Fixtures.stopB, "Dest", 52.51, 13.43)

            val routes = repo.getAllRoutes()
            val idToDelete = routes.first { it.name == "Delete" }.id
            repo.deleteRoute(idToDelete)

            val remaining = repo.getAllRoutes()
            assertEquals(1, remaining.size)
            assertEquals("Keep", remaining[0].name)
        }

    @Test
    fun updateRoute_changesAllFields() =
        runTest {
            repo.insertRoute("Old Name", Fixtures.stopA, "Old Dest", 52.50, 13.44)
            val id = repo.getAllRoutes()[0].id

            repo.updateRoute(
                id = id,
                name = "New Name",
                sourceStop = Fixtures.stopB,
                destinationName = "New Dest",
                destinationLat = 52.51,
                destinationLng = 13.43,
                destStopId = "900000099",
            )

            val updated = repo.getAllRoutes()[0]
            assertEquals("New Name", updated.name)
            assertEquals(Fixtures.stopB, updated.sourceStop)
            assertEquals("New Dest", updated.destinationName)
            assertEquals(52.51, updated.destinationLat)
            assertEquals(13.43, updated.destinationLng)
        }

    @Test
    fun getDestStopId_returnsStoredId() =
        runTest {
            repo.insertRoute(
                name = "R",
                sourceStop = Fixtures.stopA,
                destinationName = "D",
                destinationLat = 1.0,
                destinationLng = 1.0,
                destStopId = "abc123",
            )
            val id = repo.getAllRoutes()[0].id

            assertEquals("abc123", repo.getDestStopId(id))
        }

    @Test
    fun getDestStopId_unknownId_returnsNull() =
        runTest {
            assertNull(repo.getDestStopId(999L))
        }

    @Test
    fun getDestStopId_defaultsToEmptyString() =
        runTest {
            repo.insertRoute("R", Fixtures.stopA, "D", 1.0, 1.0) // no destStopId → ""
            val id = repo.getAllRoutes()[0].id

            assertEquals("", repo.getDestStopId(id))
        }

    @Test
    fun updateRoute_destStopIdUpdated() =
        runTest {
            repo.insertRoute("R", Fixtures.stopA, "D", 1.0, 1.0, destStopId = "old")
            val id = repo.getAllRoutes()[0].id

            repo.updateRoute(id, "R", Fixtures.stopA, "D", 1.0, 1.0, destStopId = "new")

            assertEquals("new", repo.getDestStopId(id))
        }
}
