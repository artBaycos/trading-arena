package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity

import com.arthurpinesi.tradingarena.domain.AgentAction
import com.arthurpinesi.tradingarena.domain.DecisionStatus
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "agent_decisions")
open class AgentDecisionEntity(

    @Id
    open var id: UUID = UUID.randomUUID(),

    @Column(name = "agent_id", nullable = false)
    open var agentId: UUID = UUID.randomUUID(),

    @Column(name = "round_id", nullable = false)
    open var roundId: UUID = UUID.randomUUID(),

    @Column(name = "asset_id")
    open var assetId: UUID? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 4)
    open var action: AgentAction = AgentAction.HOLD,

    @Column(nullable = false, columnDefinition = "NUMERIC")
    open var quantity: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, columnDefinition = "NUMERIC")
    open var confidence: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, columnDefinition = "TEXT")
    open var reasoning: String = "",

    @Column(nullable = false)
    open var timestamp: Instant = Instant.now(),

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    open var status: DecisionStatus = DecisionStatus.PENDING,

    @Column(name = "execution_error", columnDefinition = "TEXT")
    open var executionError: String? = null,

    @Column(name = "trade_id", unique = true)
    open var tradeId: UUID? = null,

    @Column(name = "model")
    open var model: String? = null,

    @Column(name = "input_tokens")
    open var inputTokens: Long? = null,

    @Column(name = "output_tokens")
    open var outputTokens: Long? = null,

    @Column(name = "total_tokens")
    open var totalTokens: Long? = null,

    @Column(name = "latency_ms")
    open var latencyMs: Long? = null



)