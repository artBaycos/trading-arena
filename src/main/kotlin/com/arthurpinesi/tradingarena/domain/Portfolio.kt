package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID

class Portfolio(
    val agentId: UUID,
    initialBalance: BigDecimal = BigDecimal("1000.00"),
    val id: UUID = UUID.randomUUID()
) {

    var balance: BigDecimal = initialBalance
        private set

    init {
        require(initialBalance >= BigDecimal.ZERO) {
            "Initial balance cannot be negative"
        }
    }

    fun debit(amount: BigDecimal) {
        require(amount > BigDecimal.ZERO) {
            "Amount must be positive"
        }

        require(balance >= amount) {
            "Insufficient balance"
        }

        balance = balance.subtract(amount)
    }

    fun credit(amount: BigDecimal) {
        require(amount > BigDecimal.ZERO) {
            "Amount must be positive"
        }

        balance = balance.add(amount)
    }

    companion object {

        fun restore(
            id: UUID,
            agentId: UUID,
            balance: BigDecimal
        ): Portfolio {
            return Portfolio(
                id = id,
                agentId = agentId,
                initialBalance = balance
            )
        }
    }
}