package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class MarketCandle(
    val assetId: UUID,
    val openTime: Instant,
    val closeTime: Instant,
    val open: BigDecimal,
    val high: BigDecimal,
    val low: BigDecimal,
    val close: BigDecimal,
    val volume: BigDecimal
) {
    init {
        require(closeTime.isAfter(openTime))
        require(low > BigDecimal.ZERO)
        require(high >= low)
        require(open in low..high)
        require(close in low..high)
        require(volume >= BigDecimal.ZERO)
    }
}