package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID

data class PositionSnapshot(
    val assetId: UUID,
    val ticker: String,
    val quantity: BigDecimal,
    val averagePrice: BigDecimal,
    val acquisitionCost: BigDecimal,
    val currentPrice: BigDecimal,
    val realizedProfit: BigDecimal
) {

    init {
        require(ticker.isNotBlank()) {
            "Ticker cannot be blank"
        }

        require(quantity > BigDecimal.ZERO) {
            "Quantity must be positive"
        }

        require(averagePrice > BigDecimal.ZERO) {
            "Average price must be positive"
        }

        require(acquisitionCost > BigDecimal.ZERO) {
            "Acquisition cost must be positive"
        }

        require(currentPrice > BigDecimal.ZERO) {
            "Current price must be positive"
        }
    }

    val marketValue: BigDecimal
        get() = quantity.multiply(currentPrice)

    val unrealizedProfit: BigDecimal
        get() = marketValue.subtract(acquisitionCost)
}