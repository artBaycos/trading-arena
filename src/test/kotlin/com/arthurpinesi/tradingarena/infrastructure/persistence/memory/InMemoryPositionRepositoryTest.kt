package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.domain.Position
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.*

class InMemoryPositionRepositoryTest {

    private val repository = InMemoryPositionRepository()

    private val portfolioId = UUID.randomUUID()
    private val assetId = UUID.randomUUID()

    @Test
    fun `should save and retrieve position by id`() {
        val position = Position(portfolioId, assetId)

        repository.save(position)

        assertEquals(
            position,
            repository.findById(position.id)
        )
    }

    @Test
    fun `should find position by portfolio and asset`() {
        val position = Position(portfolioId, assetId)

        repository.save(position)

        assertEquals(
            position,
            repository.findByPortfolioIdAndAssetId(
                portfolioId,
                assetId
            )
        )
    }

    @Test
    fun `should return null for unknown position`() {
        assertNull(repository.findById(UUID.randomUUID()))
    }

    @Test
    fun `should return null for unknown portfolio and asset`() {
        assertNull(
            repository.findByPortfolioIdAndAssetId(
                portfolioId,
                assetId
            )
        )
    }

    @Test
    fun `should return only positions from requested portfolio`() {
        val bitcoin = Position(portfolioId, UUID.randomUUID())
        val ethereum = Position(portfolioId, UUID.randomUUID())

        val otherPosition = Position(
            UUID.randomUUID(),
            UUID.randomUUID()
        )

        repository.save(bitcoin)
        repository.save(ethereum)
        repository.save(otherPosition)

        assertEquals(
            setOf(bitcoin, ethereum),
            repository.findAllByPortfolioId(portfolioId).toSet()
        )
    }

    @Test
    fun `should return empty list for unknown portfolio`() {
        assertTrue(
            repository.findAllByPortfolioId(portfolioId).isEmpty()
        )
    }

    @Test
    fun `should retrieve updated position quantity`() {
        val position = Position(portfolioId, assetId)

        repository.save(position)

        position.buy(
            BigDecimal("10"),
            BigDecimal("30")
        )

        repository.save(position)

        val saved = assertNotNull(
            repository.findById(position.id)
        )

        assertEquals(
            0,
            BigDecimal("10").compareTo(saved.quantity)
        )

        assertEquals(
            1,
            repository.findAllByPortfolioId(portfolioId).size
        )
    }
}