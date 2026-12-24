package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.port.out.AgentRepository
import com.arthurpinesi.tradingarena.application.port.out.PortfolioRepository
import com.arthurpinesi.tradingarena.domain.Agent
import com.arthurpinesi.tradingarena.domain.Portfolio
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceException
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.*

@Repository
@Profile("postgres")
class PostgresPortfolioRepositoryTest : PostgresIntegrationTest() {

    @Autowired
    private lateinit var repository: PortfolioRepository

    @Autowired
    private lateinit var agentRepository: AgentRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private fun createAgent(): Agent {
        return agentRepository.save(
            Agent(name = "Test Agent ${UUID.randomUUID()}")
        )
    }

    private fun createPortfolio(
        balance: String = "1000.00"
    ): Portfolio {

        val agent = createAgent()

        return repository.save(
            Portfolio(
                agentId = agent.id,
                initialBalance = BigDecimal(balance)
            )
        )
    }

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    private fun assertDecimal(
        expected: String,
        actual: BigDecimal
    ) {
        assertEquals(
            0,
            BigDecimal(expected).compareTo(actual)
        )
    }

    @Test
    fun `should persist a portfolio`() {

        val portfolio = createPortfolio()

        flushAndClear()

        val saved = assertNotNull(
            repository.findById(portfolio.id)
        )

        assertEquals(portfolio.id, saved.id)
        assertEquals(portfolio.agentId, saved.agentId)
        assertDecimal("1000.00", saved.balance)
    }

    @Test
    fun `should find portfolio by agent id`() {

        val portfolio = createPortfolio()

        flushAndClear()

        val saved = assertNotNull(
            repository.findByAgentId(portfolio.agentId)
        )

        assertEquals(portfolio.id, saved.id)
        assertDecimal("1000.00", saved.balance)
    }

    @Test
    fun `should return null when portfolio does not exist`() {

        assertNull(
            repository.findById(UUID.randomUUID())
        )
    }

    @Test
    fun `should return null when agent has no portfolio`() {

        val agent = createAgent()

        flushAndClear()

        assertNull(
            repository.findByAgentId(agent.id)
        )
    }

    @Test
    fun `should update portfolio balance`() {

        val portfolio = createPortfolio()

        flushAndClear()

        val restored = assertNotNull(
            repository.findById(portfolio.id)
        )

        restored.debit(BigDecimal("250.12345678"))

        repository.save(restored)

        flushAndClear()

        val updated = assertNotNull(
            repository.findById(portfolio.id)
        )

        assertDecimal(
            "749.87654322",
            updated.balance
        )

        assertEquals(portfolio.id, updated.id)
    }

    @Test
    fun `should find all portfolios`() {

        val first = createPortfolio("1000")
        val second = createPortfolio("2000")

        flushAndClear()

        val portfolios = repository.findAll()

        assertTrue(
            portfolios.any { it.id == first.id }
        )

        assertTrue(
            portfolios.any { it.id == second.id }
        )
    }

    @Test
    fun `should reject multiple portfolios for same agent`() {

        val portfolio = createPortfolio()

        flushAndClear()

        assertFailsWith<PersistenceException> {

            repository.save(
                Portfolio(
                    agentId = portfolio.agentId,
                    initialBalance = BigDecimal("500")
                )
            )

            entityManager.flush()
        }
    }

    @Test
    fun `should retrieve portfolio with pessimistic lock`() {

        val portfolio = createPortfolio()

        flushAndClear()

        val locked = assertNotNull(
            repository.findByIdForUpdate(portfolio.id)
        )

        assertEquals(portfolio.id, locked.id)

        locked.debit(BigDecimal("100"))

        repository.save(locked)

        flushAndClear()

        val updated = assertNotNull(
            repository.findById(portfolio.id)
        )

        assertDecimal("900", updated.balance)
    }

    @Test
    fun `should return null when locking unknown portfolio`() {

        assertNull(
            repository.findByIdForUpdate(
                UUID.randomUUID()
            )
        )
    }
}