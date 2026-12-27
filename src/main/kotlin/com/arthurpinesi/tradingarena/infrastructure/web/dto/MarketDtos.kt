package com.arthurpinesi.tradingarena.infrastructure.web.dto

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class MarketCandleResponse(
    val openTime: Instant,
    val closeTime: Instant,
    val open: BigDecimal,
    val high: BigDecimal,
    val low: BigDecimal,
    val close: BigDecimal,
    val volume: BigDecimal
)

data class MarketHistoryResponse(
    val assetId: UUID,
    val ticker: String,
    val interval: String,
    val hours: Int,
    val change1h: BigDecimal?,
    val change4h: BigDecimal?,
    val change24h: BigDecimal?,
    val totalVolume: BigDecimal,
    val candles: List<MarketCandleResponse>
)