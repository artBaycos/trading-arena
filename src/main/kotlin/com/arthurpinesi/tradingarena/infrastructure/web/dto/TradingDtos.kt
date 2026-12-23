package com.arthurpinesi.tradingarena.infrastructure.web.dto

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class AgentResponse(
    val id: UUID,
    val name: String
)

data class PortfolioResponse(
    val id: UUID,
    val agentId: UUID,
    val balance: BigDecimal
)

data class AssetResponse(
    val id: UUID,
    val name: String,
    val ticker: String,
    val price: BigDecimal?
)

data class PositionResponse(
    val id: UUID,
    val assetId: UUID,
    val quantity: BigDecimal,
    val averagePrice: BigDecimal,
    val realizedProfit: BigDecimal,
    val currentPrice: BigDecimal?,
    val marketValue: BigDecimal?,
    val unrealizedProfit: BigDecimal?
)

data class TradeRequest(
    val portfolioId: UUID,
    val assetId: UUID,
    val quantity: BigDecimal
)

data class TradeResponse(
    val id: UUID,
    val portfolioId: UUID,
    val assetId: UUID,
    val side: String,
    val quantity: BigDecimal,
    val price: BigDecimal,
    val totalAmount: BigDecimal,
    val realizedProfit: BigDecimal,
    val timestamp: Instant
)

data class ErrorResponse(
    val status: Int,
    val message: String,
    val timestamp: Instant = Instant.now()
)