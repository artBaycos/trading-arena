package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class Trade(
    val portfolioId: UUID,
    val assetId: UUID,
    val side: TradeSide,
    val quantity: BigDecimal,
    val price: BigDecimal,
    val realizedProfit: BigDecimal = BigDecimal.ZERO,
    val timestamp: Instant = Instant.now(),
    val id: UUID = UUID.randomUUID()
) {
    init {
        require(quantity > BigDecimal.ZERO) {
            "Quantity must be positive"
        }

        require(price > BigDecimal.ZERO) {
            "Price must be positive"
        }

        require(
            side != TradeSide.BUY ||
                    realizedProfit.signum() == 0
        ) {
            "Buy cannot generate realized profit"
        }
    }

    val totalAmount: BigDecimal
        get() = quantity.multiply(price)
}