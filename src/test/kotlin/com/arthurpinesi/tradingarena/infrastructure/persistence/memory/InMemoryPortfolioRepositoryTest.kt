package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.domain.Portfolio
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.*

class InMemoryPortfolioRepositoryTest {

    private val repository = InMemoryPortfolioRepository()

    @Test
    fun `should save and retrieve portfolio by id`() {
        val portfolio = Portfolio(agentId = UUID.randomUUID())

        repository.save(portfolio)

        assertEquals(
            portfolio,
            repository.findById(portfolio.id)
        )
    }

    @Test
    fun `should find portfolio by agent id`() {
        val agentId = UUID.randomUUID()
        val portfolio = Portfolio(agentId = agentId)

        repository.save(portfolio)

        assertEquals(
            portfolio,
            repository.findByAgentId(agentId)
        )
    }

    @Test
    fun `should return null for unknown portfolio`() {
        assertNull(repository.findById(UUID.randomUUID()))
    }

    @Test
    fun `should return null for unknown agent`() {
        assertNull(repository.findByAgentId(UUID.randomUUID()))
    }

    @Test
    fun `should return all portfolios`() {
        val first = Portfolio(agentId = UUID.randomUUID())
        val second = Portfolio(agentId = UUID.randomUUID())

        repository.save(first)
        repository.save(second)

        assertEquals(
            setOf(first, second),
            repository.findAll().toSet()
        )
    }

    @Test
    fun `should return empty list when no portfolios exist`() {
        assertTrue(repository.findAll().isEmpty())
    }

    @Test
    fun `should retrieve updated portfolio balance`() {
        val portfolio = Portfolio(agentId = UUID.randomUUID())

        repository.save(portfolio)

        portfolio.debit(BigDecimal("100"))

        repository.save(portfolio)

        val saved = assertNotNull(
            repository.findById(portfolio.id)
        )

        assertEquals(
            0,
            BigDecimal("900").compareTo(saved.balance)
        )

        assertEquals(1, repository.findAll().size)
    }
}