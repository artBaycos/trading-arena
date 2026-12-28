package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class EquitySnapshot(
    val portfolioId: UUID,
    val agentId: UUID,
    val capturedAt: Instant,
    val slotAt: Instant,
    val cash: BigDecimal,
    val marketValue: BigDecimal,
    val equity: BigDecimal,
    val realizedProfit: BigDecimal,
    val unrealizedProfit: BigDecimal,
    val exposurePct: BigDecimal
)
