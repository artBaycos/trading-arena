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

        val newQuantity = this.quantity + quantity
        val newCost = acquisitionCost + quantity.multiply(price)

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

        require(quantity <= this.quantity) {
            "Insufficient asset quantity"
        }

        val soldCost = if (quantity.compareTo(this.quantity) == 0) {
            acquisitionCost
        } else {
            acquisitionCost.multiply(quantity)
                .divide(this.quantity, MathContext.DECIMAL128)
        }

        val profit = quantity.multiply(price) - soldCost

        realizedProfit += profit
        acquisitionCost -= soldCost
        this.quantity -= quantity

        averagePrice = if (this.quantity.signum() == 0) {
            BigDecimal.ZERO
        } else {
            acquisitionCost.divide(
                this.quantity,
                MathContext.DECIMAL128
            )
        }

        return profit
    }

    fun totalCost(): BigDecimal {
        return acquisitionCost
    }

    fun marketValue(price: BigDecimal): BigDecimal {
        require(price > BigDecimal.ZERO) {
            "Price must be positive"
        }

        return quantity.multiply(price)
    }

    fun unrealizedProfit(price: BigDecimal): BigDecimal {
        return marketValue(price) - totalCost()
    }

    fun isClosed(): Boolean {
        return quantity.signum() == 0
    }
}