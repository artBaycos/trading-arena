package com.arthurpinesi.tradingarena.application.command

import java.math.BigDecimal
import java.util.UUID

data class TradeCommand(
    val portfolioId: UUID,
    val assetId: UUID,
    val quantity: BigDecimal
) {
    init {
        require(quantity > BigDecimal.ZERO) {
            "Quantity must be positive"
        }
    }
}