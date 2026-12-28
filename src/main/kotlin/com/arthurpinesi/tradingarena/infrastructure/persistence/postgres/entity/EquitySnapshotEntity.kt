package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity

import jakarta.persistence.*
import java.io.Serializable
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

// Composite key matches the existing V101 migration.
@Embeddable
data class EquitySnapshotId(
    @Column(name = "portfolio_id", nullable = false)
    var portfolioId: UUID = UUID(0, 0),
    @Column(name = "slot_at", nullable = false)
    var slotAt: Instant = Instant.EPOCH
) : Serializable

@Entity
@Table(name = "equity_snapshots")
open class EquitySnapshotEntity(
    @EmbeddedId
    open var id: EquitySnapshotId,
    @Column(name = "agent_id", nullable = false)
    open var agentId: UUID,
    @Column(name = "captured_at", nullable = false)
    open var capturedAt: Instant,
    @Column(nullable = false, columnDefinition = "numeric")
    open var cash: BigDecimal,
    @Column(name = "market_value", nullable = false, columnDefinition = "numeric")
    open var marketValue: BigDecimal,
    @Column(nullable = false, columnDefinition = "numeric")
    open var equity: BigDecimal,
    @Column(name = "realized_profit", nullable = false, columnDefinition = "numeric")
    open var realizedProfit: BigDecimal,
    @Column(name = "unrealized_profit", nullable = false, columnDefinition = "numeric")
    open var unrealizedProfit: BigDecimal,
    @Column(name = "exposure_pct", nullable = false, columnDefinition = "numeric")
    open var exposurePct: BigDecimal
)
