package com.arthurpinesi.tradingarena.infrastructure.scheduler

import java.sql.Connection
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID
import java.util.concurrent.Executor
import javax.sql.DataSource

internal data class ScheduledRound(
    val id: UUID,
    val scheduledAt: Instant,
    val nextAttemptAt: Instant,
    val payload: String?,
    val status: String
)

/** A dedicated session lock prevents overlapping schedulers without keeping a
 * SQL transaction open while external providers respond. */
internal class PostgresRoundStore(private val dataSource: DataSource) {
    fun withLock(block: (Session) -> Unit) {
        dataSource.connection.use { connection ->
            connection.autoCommit = true
            val acquired = connection.createStatement().use { statement ->
                statement.executeQuery("SELECT pg_try_advisory_lock(73641720260401)").use {
                    it.next() && it.getBoolean(1)
                }
            }
            if (!acquired) return
            try {
                block(Session(connection))
            } finally {
                try {
                    val unlocked = connection.createStatement().use { statement ->
                        statement.executeQuery("SELECT pg_advisory_unlock(73641720260401)").use {
                            it.next() && it.getBoolean(1)
                        }
                    }
                    check(unlocked) { "Trading round lock was lost" }
                } catch (exception: Exception) {
                    // Never return a session with uncertain lock ownership to the pool.
                    connection.abort(Executor { it.run() })
                    throw exception
                }
            }
        }
    }

    internal class Session(private val connection: Connection) {
        fun now(): Instant = connection.createStatement().use { statement ->
            statement.executeQuery("SELECT clock_timestamp()").use {
                check(it.next())
                it.getObject(1, OffsetDateTime::class.java).toInstant()
            }
        }

        fun active(): ScheduledRound? = connection.createStatement().use { statement ->
            statement.executeQuery(
                "SELECT id, scheduled_at, next_attempt_at, snapshot_payload, status " +
                    "FROM trading_rounds WHERE finished_at IS NULL"
            ).use {
                if (!it.next()) null else ScheduledRound(
                    id = it.getObject("id", UUID::class.java),
                    scheduledAt = it.getObject("scheduled_at", OffsetDateTime::class.java).toInstant(),
                    nextAttemptAt = it.getObject("next_attempt_at", OffsetDateTime::class.java).toInstant(),
                    payload = it.getString("snapshot_payload"),
                    status = it.getString("status")
                )
            }
        }

        fun bootstrap(intervalMs: Long): ScheduledRound {
            active()?.let { return it }
            val latest = connection.createStatement().use { statement ->
                statement.executeQuery("SELECT MAX(timestamp) FROM agent_decisions").use {
                    check(it.next())
                    it.getTimestamp(1)?.toInstant()
                }
            }
            val now = now()
            // Preserve the existing cadence on the first deployment. No catch-up loop.
            val next = latest?.plusMillis(intervalMs)?.let { maxOf(it, now) } ?: now
            insert(next)
            return checkNotNull(active())
        }

        private fun insert(at: Instant) {
            connection.prepareStatement(
                "INSERT INTO trading_rounds(id, scheduled_at, next_attempt_at, status) VALUES (?, ?, ?, 'SCHEDULED')"
            ).use {
                it.setObject(1, UUID.randomUUID())
                it.setObject(2, at.atOffset(ZoneOffset.UTC))
                it.setObject(3, at.atOffset(ZoneOffset.UTC))
                check(it.executeUpdate() == 1)
            }
        }

        fun start(id: UUID) {
            connection.prepareStatement(
                "UPDATE trading_rounds SET status = 'RUNNING', " +
                    "started_at = COALESCE(started_at, clock_timestamp()), attempt_count = attempt_count + 1 " +
                    "WHERE id = ? AND finished_at IS NULL"
            ).use {
                it.setObject(1, id)
                check(it.executeUpdate() == 1)
            }
        }

        fun saveSnapshot(id: UUID, payload: String) {
            connection.prepareStatement(
                "UPDATE trading_rounds SET snapshot_payload = ? WHERE id = ? " +
                    "AND finished_at IS NULL AND snapshot_payload IS NULL"
            ).use {
                it.setString(1, payload)
                it.setObject(2, id)
                check(it.executeUpdate() == 1)
            }
        }

        fun retry(id: UUID, at: Instant, reason: String) {
            connection.prepareStatement(
                "UPDATE trading_rounds SET status = 'RETRY_WAIT', next_attempt_at = ?, last_error = ? " +
                    "WHERE id = ? AND finished_at IS NULL"
            ).use {
                it.setObject(1, at.atOffset(ZoneOffset.UTC))
                it.setString(2, reason.take(1000))
                it.setObject(3, id)
                check(it.executeUpdate() == 1)
            }
        }

        fun block(id: UUID, reason: String) {
            connection.prepareStatement(
                "UPDATE trading_rounds SET status = 'BLOCKED', last_error = ? WHERE id = ? AND finished_at IS NULL"
            ).use {
                it.setString(1, reason.take(1000))
                it.setObject(2, id)
                check(it.executeUpdate() == 1)
            }
        }

        fun finish(id: UUID, status: String, reason: String?, intervalMs: Long) {
            require(status in setOf("COMPLETED", "COMPLETED_WITH_ERRORS", "PARTIAL", "EXPIRED"))
            // Commit completion and the next schedule together. A crash cannot
            // leave the scheduler without a next round.
            connection.autoCommit = false
            try {
                val now = now()
                connection.prepareStatement(
                    "UPDATE trading_rounds SET status = ?, finished_at = ?, last_error = ?, active_slot = NULL " +
                        "WHERE id = ? AND finished_at IS NULL"
                ).use {
                    it.setString(1, status)
                    it.setObject(2, now.atOffset(ZoneOffset.UTC))
                    it.setString(3, reason?.take(1000))
                    it.setObject(4, id)
                    check(it.executeUpdate() == 1)
                }
                insert(now.plusMillis(intervalMs))
                connection.commit()
            } catch (exception: Exception) {
                connection.rollback()
                throw exception
            } finally {
                connection.autoCommit = true
            }
        }
    }
}
