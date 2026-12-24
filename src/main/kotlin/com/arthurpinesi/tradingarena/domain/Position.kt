package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.math.MathContext
import java.util.UUID

class Position(
    val portfolioId: UUID,
    val assetId: UUID,
    val id: UUID = UUID.randomUUID()
) {

    var quantity: BigDecimal = BigDecimal.ZERO
        private set

    var averagePrice: BigDecimal = BigDecimal.ZERO
        private set

    var realizedProfit: BigDecimal = BigDecimal.ZERO
        private set

    private var acquisitionCost: BigDecimal = BigDecimal.ZERO

    fun buy(quantity: BigDecimal, price: BigDecimal) {
        require(quantity > BigDecimal.ZERO) {
            "Quantity must be positive"
        }

        require(price > BigDecimal.ZERO) {
            "Price must be positive"
        }

        val newQuantity = this.quantity.add(quantity)

        val newCost = acquisitionCost.add(
            quantity.multiply(price)
        )

        averagePrice = newCost.divide(
            newQuantity,
            MathContext.DECIMAL128
        )

        acquisitionCost = newCost
        this.quantity = newQuantity
    }

    fun sell(
        quantity: BigDecimal,
        price: BigDecimal
    ): BigDecimal {

        require(quantity > BigDecimal.ZERO) {
            "Quantity must be positive"
        }

        require(price > BigDecimal.ZERO) {
            "Price must be positive"
        }

        require(this.quantity >= quantity) {
            "Insufficient quantity"
        }

        val soldCost =
            if (this.quantity.compareTo(quantity) == 0) {
                acquisitionCost
            } else {
                acquisitionCost.multiply(quantity)
                    .divide(
                        this.quantity,
                        MathContext.DECIMAL128
                    )
            }

        val profit = quantity.multiply(price)
            .subtract(soldCost)

        realizedProfit = realizedProfit.add(profit)

        acquisitionCost = acquisitionCost.subtract(soldCost)

        this.quantity = this.quantity.subtract(quantity)

        averagePrice =
            if (isClosed()) {
                BigDecimal.ZERO
            } else {
                acquisitionCost.divide(
                    this.quantity,
                    MathContext.DECIMAL128
                )
            }

        return profit
    }

    fun totalCost(): BigDecimal = acquisitionCost

    fun marketValue(price: BigDecimal): BigDecimal {
        require(price > BigDecimal.ZERO) {
            "Price must be positive"
        }

        return quantity.multiply(price)
    }

    fun unrealizedProfit(price: BigDecimal): BigDecimal {
        return marketValue(price).subtract(acquisitionCost)
    }

    fun isClosed(): Boolean {
        return quantity.compareTo(BigDecimal.ZERO) == 0
    }

    companion object {

        fun restore(
            id: UUID,
            portfolioId: UUID,
            assetId: UUID,
            quantity: BigDecimal,
            averagePrice: BigDecimal,
            acquisitionCost: BigDecimal,
            realizedProfit: BigDecimal
        ): Position {

            require(quantity >= BigDecimal.ZERO) {
                "Quantity cannot be negative"
            }

            require(averagePrice >= BigDecimal.ZERO) {
                "Average price cannot be negative"
            }

            require(acquisitionCost >= BigDecimal.ZERO) {
                "Acquisition cost cannot be negative"
            }

            if (quantity.signum() == 0) {
                require(averagePrice.signum() == 0)
                require(acquisitionCost.signum() == 0)
            } else {
                require(acquisitionCost.signum() > 0)

                val expectedAverage = acquisitionCost.divide(
                    quantity,
                    MathContext.DECIMAL128
                )

                require(
                    averagePrice.compareTo(expectedAverage) == 0
                ) {
                    "Average price does not match acquisition cost"
                }
            }

            return Position(
                id = id,
                portfolioId = portfolioId,
                assetId = assetId
            ).apply {
                this.quantity = quantity
                this.averagePrice = averagePrice
                this.acquisitionCost = acquisitionCost
                this.realizedProfit = realizedProfit
            }
        }
    }
}