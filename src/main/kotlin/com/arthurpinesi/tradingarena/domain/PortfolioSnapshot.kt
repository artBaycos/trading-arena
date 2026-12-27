package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID

class PortfolioSnapshot(
    val portfolioId: UUID,
    val agentId: UUID,
    val balance: BigDecimal,
    positions: List<PositionSnapshot>,
    val realizedProfit: BigDecimal = BigDecimal.ZERO
) {

    private val positionsByAsset =
        positions.associateBy { it.assetId }

    init {
        require(balance >= BigDecimal.ZERO) {
            "Balance cannot be negative"
        }

        require(positionsByAsset.size == positions.size) {
            "Portfolio cannot contain duplicated assets"
        }
    }

    val investedValue: BigDecimal
        get() = positionsByAsset.values.fold(
            BigDecimal.ZERO
        ) { total, position ->
            total.add(position.acquisitionCost)
        }

    val marketValue: BigDecimal
        get() = positionsByAsset.values.fold(
            BigDecimal.ZERO
        ) { total, position ->
            total.add(position.marketValue)
        }

    val totalEquity: BigDecimal
        get() = balance.add(marketValue)

    val unrealizedProfit: BigDecimal
        get() = marketValue.subtract(investedValue)

    val totalProfit: BigDecimal
        get() = realizedProfit.add(unrealizedProfit)

    fun getPositions(): List<PositionSnapshot> {
        return positionsByAsset.values.toList()
    }

    fun getPosition(assetId: UUID): PositionSnapshot? {
        return positionsByAsset[assetId]
    }
}