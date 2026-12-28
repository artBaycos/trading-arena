package com.arthurpinesi.tradingarena.infrastructure.scheduler

import com.arthurpinesi.tradingarena.application.port.out.AgentRepository
import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.application.port.out.DecisionRepository
import com.arthurpinesi.tradingarena.application.service.AgentEngine
import com.arthurpinesi.tradingarena.application.service.CapturedMarketSnapshot
import com.arthurpinesi.tradingarena.application.service.MarketSnapshotService
import com.arthurpinesi.tradingarena.domain.DecisionStatus
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID
import javax.sql.DataSource

data class RoundParticipant(val id: UUID, val name: String)
data class RoundPayload(
    val market: CapturedMarketSnapshot,
    val participants: List<RoundParticipant>
)

@Component
@Profile("postgres")
@ConditionalOnProperty(prefix = "arena.trading", name = ["enabled"], havingValue = "true")
class PersistentTradingScheduler(
    private val agentRepository: AgentRepository,
    private val marketSnapshotService: MarketSnapshotService,
    private val agentEngine: AgentEngine,
    private val agentStrategy: AgentStrategy,
    private val decisionRepository: DecisionRepository,
    private val objectMapper: ObjectMapper,
    dataSource: DataSource,
    @Value("\${arena.trading.interval-ms:900000}") private val intervalMs: Long,
    @Value("\${arena.trading.retry-ms:30000}") private val retryMs: Long,
    @Value("\${arena.trading.snapshot-ttl-ms:90000}") private val snapshotTtlMs: Long
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val store = PostgresRoundStore(dataSource)

    init {
        require(intervalMs > 0 && retryMs > 0 && snapshotTtlMs > 0)
    }

    @Scheduled(
        fixedDelayString = "\${arena.trading.poll-ms:15000}",
        initialDelayString = "\${arena.trading.initial-delay-ms:10000}"
    )
    fun executeRound() {
        try {
            store.withLock { session ->
                val round = session.bootstrap(intervalMs)
                if (round.status == "BLOCKED" || session.now().isBefore(round.nextAttemptAt)) return@withLock
                session.start(round.id)
                try {
                    runRound(session, round)
                } catch (exception: Exception) {
                    // Do not expose provider response bodies, prompts or API keys.
                    logger.warn("Round {} will retry: {}", round.id, exception.javaClass.simpleName)
                    session.retry(round.id, session.now().plusMillis(retryMs),
                        exception.javaClass.simpleName)
                }
            }
        } catch (exception: Exception) {
            logger.error("Persistent trading scheduler unavailable: {}", exception.javaClass.simpleName)
        }
    }

    private fun runRound(session: PostgresRoundStore.Session, round: ScheduledRound) {
        val payload = if (round.payload == null) {
            val participants = agentRepository.findAll().sortedBy { it.name }
                .map { RoundParticipant(it.id, it.name) }
            check(participants.isNotEmpty()) { "No agents registered" }
            val market = marketSnapshotService.captureForRound(round.id)
            RoundPayload(market, participants).also {
                // Persist before invoking a single agent.
                session.saveSnapshot(round.id, objectMapper.writeValueAsString(it))
            }
        } else {
            objectMapper.readValue(round.payload, RoundPayload::class.java)
        }

        check(payload.market.roundId == round.id)
        check(payload.participants.isNotEmpty())
        check(payload.participants.map { it.id }.distinct().size == payload.participants.size)
        val snapshot = payload.market.toSnapshot()
        val expiresAt = payload.market.timestamp.plusMillis(snapshotTtlMs)
        logger.info("ROUND {} | Scheduled: {} | Snapshot: {}", round.id, round.scheduledAt, payload.market.timestamp)

        fun statuses() = payload.participants.associate { participant ->
            participant.id to decisionRepository.findByAgentIdAndRoundId(participant.id, round.id)?.status
        }

        fun finishIfComplete(current: Map<UUID, DecisionStatus?>): Boolean {
            if (current.values.any { it == DecisionStatus.PENDING }) {
                session.block(round.id, "Persisted PENDING decision: manual reconciliation required")
                logger.error("Round {} BLOCKED: persisted PENDING decision", round.id)
                return true
            }
            if (current.values.any { it == null }) return false
            val failed = current.values.count { it == DecisionStatus.FAILED }
            val status = if (failed == 0) "COMPLETED" else "COMPLETED_WITH_ERRORS"
            session.finish(round.id, status, if (failed == 0) null else "$failed failed decisions", intervalMs)
            logger.info("ROUND {} | {}", round.id, status)
            return true
        }

        fun expire(current: Map<UUID, DecisionStatus?>) {
            val missing = current.values.count { it == null }
            val status = if (missing == current.size) "EXPIRED" else "PARTIAL"
            session.finish(round.id, status, "$missing missing decisions; snapshot expired", intervalMs)
            logger.warn("ROUND {} | {} | Missing decisions: {}", round.id, status, missing)
        }

        var current = statuses()
        if (finishIfComplete(current)) return
        for (participant in payload.participants) {
            if (current[participant.id] != null) continue

            // This also checks that our dedicated database connection is alive.
            if (!session.now().isBefore(expiresAt)) {
                expire(current)
                return
            }

            try {
                val result = agentEngine.executeGuarded(participant.id, snapshot, agentStrategy) {
                    check(session.now().isBefore(expiresAt)) { "Round snapshot expired before persistence" }
                }
                logger.info("Agent: {} | Action: {} | Status: {} | Confidence: {}",
                    participant.name, result.decision.action, result.status, result.decision.confidence)
                logger.info("Agent: {} | Reasoning: {}", participant.name, result.decision.reasoning)
            } catch (exception: Exception) {
                logger.warn("Agent {} failed to produce a persisted decision: {}",
                    participant.name, exception.javaClass.simpleName)
            }

            current = statuses()
            if (finishIfComplete(current)) return
        }

        val now: Instant = session.now()
        if (!now.isBefore(expiresAt)) {
            expire(current)
        } else {
            session.retry(round.id, minOf(now.plusMillis(retryMs), expiresAt),
                "Missing persisted decisions")
        }
    }
}
