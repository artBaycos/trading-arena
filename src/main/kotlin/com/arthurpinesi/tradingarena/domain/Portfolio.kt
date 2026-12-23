package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID

class Portfolio(

    val agentId: UUID,
    initialBalance: BigDecimal = BigDecimal("1000.00"),
    val id: UUID = UUID.randomUUID()
)
{

    var balance: BigDecimal = initialBalance
        private set

    init {
        require(balance >= BigDecimal.ZERO) { "Amount must be positive" }
    }


    fun debit(amount: BigDecimal) {

        require(amount > BigDecimal.ZERO) {
            "Amount must be positive"
        }

        require(balance >= amount) {
            "Insufficient funds"
        }

        balance -= amount
    }

    fun credit(amount: BigDecimal) {

        require(amount > BigDecimal.ZERO) {
            "Amount must be positive"
        }

        balance += amount
    }
}