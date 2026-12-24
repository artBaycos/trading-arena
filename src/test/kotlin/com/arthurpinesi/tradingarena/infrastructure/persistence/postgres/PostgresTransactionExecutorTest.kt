package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.Agent
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.util.UUID
import kotlin.test.*

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PostgresTransactionExecutorTest : PostgresIntegrationTest() {

    @Autowired
    private lateinit var executor: TransactionExecutor

    @Autowired
    private lateinit var agentRepository: AgentRepository

    @Test
    fun `should execute action and return result`() {

        val result = executor.execute {
            "Transaction completed"
        }

        assertEquals("Transaction completed", result)
    }

    @Test
    fun `should execute inside active transaction`() {

        assertFalse(
            TransactionSynchronizationManager
                .isActualTransactionActive()
        )

        executor.execute {

            assertTrue(
                TransactionSynchronizationManager
                    .isActualTransactionActive()
            )
        }

        assertFalse(
            TransactionSynchronizationManager
                .isActualTransactionActive()
        )
    }

    @Test
    fun `should commit successful transaction`() {

        val agent = Agent(
            name = "Commit Test ${UUID.randomUUID()}"
        )

        executor.execute {
            agentRepository.save(agent)
        }

        val saved = assertNotNull(
            agentRepository.findById(agent.id)
        )

        assertEquals(agent.name, saved.name)
    }

    @Test
    fun `should rollback failed transaction`() {

        val agent = Agent(
            name = "Rollback Test ${UUID.randomUUID()}"
        )

        val exception = assertFailsWith<IllegalStateException> {

            executor.execute {

                agentRepository.save(agent)

                throw IllegalStateException(
                    "Simulated transaction failure"
                )
            }
        }

        assertEquals(
            "Simulated transaction failure",
            exception.message
        )

        assertNull(
            agentRepository.findById(agent.id)
        )
    }
}