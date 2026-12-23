package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.*

data class MarketQuote(
    val assetId: UUID,
    val price: BigDecimal,
    val high: BigDecimal,
    val low: BigDecimal,
    val timestamp: Instant
){

    init {
        require(price > BigDecimal.ZERO) { "Price of asset must be positive" }
        require(low  > BigDecimal.ZERO) { "Low price must be positive" }
        require(high >= low) { "High price of asset must be higher then lower" }
        require(price in low..high) { "Price of asset is not between higher or lower" }
    }
}

