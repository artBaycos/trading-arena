package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.port.out.TransactionExecutor
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

@Component
@Profile("postgres")
class PostgresTransactionExecutor(
    transactionManager: PlatformTransactionManager
) : TransactionExecutor {

    private val template = TransactionTemplate(
        transactionManager
    )

    override fun <T : Any> execute(action: () -> T): T {
        return checkNotNull(
            template.execute {
                action()
            }
        )
    }
}