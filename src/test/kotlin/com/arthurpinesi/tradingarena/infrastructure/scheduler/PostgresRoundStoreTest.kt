package com.arthurpinesi.tradingarena.infrastructure.scheduler

import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.Assertions.*
import org.springframework.jdbc.datasource.DriverManagerDataSource
import org.testcontainers.containers.PostgreSQLContainer
import java.time.Instant
import java.util.UUID
import javax.sql.DataSource

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PostgresRoundStoreTest {
    private var postgres: PostgreSQLContainer<Nothing>? = null
    private lateinit var admin: DriverManagerDataSource
    private lateinit var dataSource: DataSource
    private lateinit var store: PostgresRoundStore
    private lateinit var schema: String

    @BeforeAll
    fun startDatabase() {
        // Optional override exclusively for a disposable local test database.
        val testUrl = System.getenv("ARENA_ROUND_TEST_JDBC_URL")
        if (testUrl != null) {
            require(testUrl.startsWith("jdbc:postgresql://127.0.0.1:"))
            admin = DriverManagerDataSource(testUrl,
                System.getenv("ARENA_ROUND_TEST_DB_USER") ?: "arena",
                System.getenv("ARENA_ROUND_TEST_DB_PASSWORD") ?: "")
        } else {
            val container = PostgreSQLContainer<Nothing>("postgres:17-alpine")
            container.start()
            postgres = container
            admin = DriverManagerDataSource(container.jdbcUrl, container.username, container.password)
        }
        admin.setDriverClassName("org.postgresql.Driver")
    }

    @AfterAll
    fun stopDatabase() { postgres?.stop() }

    @BeforeEach
    fun createSchema() {
        schema = "round_test_" + UUID.randomUUID().toString().replace("-", "")
        admin.connection.use { it.createStatement().use { s -> s.execute("CREATE SCHEMA $schema") } }
        val url = requireNotNull(admin.url)
        dataSource = DriverManagerDataSource(
            url + (if ("?" in url) "&" else "?") + "currentSchema=$schema",
            requireNotNull(admin.username), admin.password ?: ""
        )
        dataSource.connection.use { c ->
            c.createStatement().use { s ->
                s.execute("CREATE TABLE agent_decisions (timestamp TIMESTAMP WITH TIME ZONE NOT NULL)")
                val sql = checkNotNull(javaClass.getResourceAsStream("/db/migration/V100__create_trading_rounds.sql"))
                    .bufferedReader().use { it.readText() }
                s.execute(sql)
            }
        }
        store = PostgresRoundStore(dataSource)
    }

    @AfterEach
    fun dropSchema() {
        if (::schema.isInitialized) {
            admin.connection.use { it.createStatement().use { s -> s.execute("DROP SCHEMA $schema CASCADE") } }
        }
    }

    @Test
    fun `should retain the scheduled round after restart`() {
        lateinit var first: ScheduledRound
        store.withLock { first = it.bootstrap(3600000) }
        PostgresRoundStore(dataSource).withLock {
            assertEquals(first, it.bootstrap(3600000))
        }
    }

    @Test
    fun `should respect existing decision cadence on first deployment`() {
        dataSource.connection.use { c -> c.createStatement().use {
            it.execute("INSERT INTO agent_decisions VALUES (clock_timestamp())")
        } }
        store.withLock {
            val round = it.bootstrap(3600000)
            assertTrue(round.scheduledAt.isAfter(it.now().plusSeconds(3500)))
        }
    }

    @Test
    fun `should prevent overlapping scheduler sessions`() {
        store.withLock {
            var secondEntered = false
            PostgresRoundStore(dataSource).withLock { secondEntered = true }
            assertFalse(secondEntered)
        }
        var enteredAfterRelease = false
        store.withLock { enteredAfterRelease = true }
        assertTrue(enteredAfterRelease)
    }

    @Test
    fun `should persist retry and original payload`() {
        lateinit var id: UUID
        lateinit var next: Instant
        store.withLock {
            id = it.bootstrap(3600000).id
            it.start(id)
            it.saveSnapshot(id, "{\"snapshot\":\"original\"}")
            next = it.now().plusSeconds(30)
            it.retry(id, next, "Agent unavailable")
        }
        store.withLock {
            val round = it.bootstrap(3600000)
            assertEquals(id, round.id)
            assertEquals(next, round.nextAttemptAt)
            assertEquals("RETRY_WAIT", round.status)
            assertEquals("{\"snapshot\":\"original\"}", round.payload)
        }
    }

    @Test
    fun `should commit completion and next schedule together`() {
        lateinit var finishedId: UUID
        store.withLock {
            finishedId = it.bootstrap(3600000).id
            it.start(finishedId)
            it.finish(finishedId, "PARTIAL", "Snapshot expired", 3600000)
        }
        store.withLock {
            val next = it.bootstrap(3600000)
            assertNotEquals(finishedId, next.id)
            assertEquals("SCHEDULED", next.status)
            assertTrue(next.nextAttemptAt.isAfter(it.now().plusSeconds(3500)))
        }
        dataSource.connection.use { c -> c.createStatement().use { s ->
            s.executeQuery("SELECT status FROM trading_rounds WHERE finished_at IS NOT NULL").use {
                assertTrue(it.next())
                assertEquals("PARTIAL", it.getString(1))
                assertFalse(it.next())
            }
        } }
    }

    @Test
    fun `should retain blocked rounds across restart`() {
        lateinit var id: UUID
        store.withLock {
            id = it.bootstrap(3600000).id
            it.block(id, "PENDING decision")
        }
        store.withLock {
            val round = it.bootstrap(3600000)
            assertEquals(id, round.id)
            assertEquals("BLOCKED", round.status)
        }
    }
}
