package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.application.port.out.TransactionExecutor

class InMemoryTransactionExecutor : TransactionExecutor {

    override fun <T : Any> execute(action: () -> T): T {
        return action()
    }
}