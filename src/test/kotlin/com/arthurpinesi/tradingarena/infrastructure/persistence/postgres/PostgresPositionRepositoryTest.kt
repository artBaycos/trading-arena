package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.*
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
class PostgresPositionRepositoryTest : PostgresIntegrationTest() {

    @Autowired
    private lateinit var repository: PositionRepository

    @Autowired
    private lateinit var agentRepository: AgentRepository

    @Autowired
    private lateinit var portfolioRepository: PortfolioRepository

    @Autowired
    private lateinit var assetRepository: AssetRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private lateinit var portfolio: Portfolio
    private lateinit var asset: Asset

    @BeforeTest
    fun setup() {

        val agent = agentRepository.save(
            Agent(name = "Test Agent ${UUID.randomUUID()}")
        )

        portfolio = portfolioRepository.save(
            Portfolio(agentId = agent.id)
        )

        asset = assetRepository.save(
            Asset(
                name = "Test Bitcoin",
                ticker = UUID.randomUUID().toString().take(12)
            )
        )

        flushAndClear()
    }

    private fun createPosition(): Position {

        val position = Position(
            portfolioId = portfolio.id,
            assetId = asset.id
        )

        position.buy(
            BigDecimal("5"),
            BigDecimal("100")
        )

        return repository.save(position)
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
            BigDecimal(expected).compareTo(actual),
            "Expected $expected but was $actual"
        )
    }

    @Test
    fun `should persist a position`() {

        val position = createPosition()

        flushAndClear()

        val saved = assertNotNull(
            repository.findById(position.id)
        )

        assertEquals(position.id, saved.id)
        assertEquals(portfolio.id, saved.portfolioId)
        assertEquals(asset.id, saved.assetId)

        assertDecimal("5", saved.quantity)
        assertDecimal("100", saved.averagePrice)
        assertDecimal("500", saved.totalCost())
        assertDecimal("0", saved.realizedProfit)
    }

    @Test
    fun `should find position by portfolio and asset`() {

        val position = createPosition()

        flushAndClear()

        val saved = assertNotNull(
            repository.findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
        )

        assertEquals(position.id, saved.id)
    }

    @Test
    fun `should return null when position does not exist`() {

        assertNull(
            repository.findById(UUID.randomUUID())
        )
    }

    @Test
    fun `should return null when portfolio has no position for asset`() {

        assertNull(
            repository.findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
        )
    }

    @Test
    fun `should update existing position`() {

        val position = createPosition()

        flushAndClear()

        val restored = assertNotNull(
            repository.findById(position.id)
        )

        restored.buy(
            BigDecimal("5"),
            BigDecimal("200")
        )

        repository.save(restored)

        flushAndClear()

        val updated = assertNotNull(
            repository.findById(position.id)
        )

        assertDecimal("10", updated.quantity)
        assertDecimal("150", updated.averagePrice)
        assertDecimal("1500", updated.totalCost())

        assertEquals(position.id, updated.id)
    }

    @Test
    fun `should persist realized profit`() {

        val position = createPosition()

        flushAndClear()

        val restored = assertNotNull(
            repository.findById(position.id)
        )

        restored.sell(
            BigDecimal("2"),
            BigDecimal("150")
        )

        repository.save(restored)

        flushAndClear()

        val updated = assertNotNull(
            repository.findById(position.id)
        )

        assertDecimal("3", updated.quantity)
        assertDecimal("100", updated.averagePrice)
        assertDecimal("300", updated.totalCost())
        assertDecimal("100", updated.realizedProfit)
    }

    @Test
    fun `should persist realized loss`() {

        val position = createPosition()

        flushAndClear()

        val restored = assertNotNull(
            repository.findById(position.id)
        )

        restored.sell(
            BigDecimal("2"),
            BigDecimal("80")
        )

        repository.save(restored)

        flushAndClear()

        val updated = assertNotNull(
            repository.findById(position.id)
        )

        assertDecimal("3", updated.quantity)
        assertDecimal("-40", updated.realizedProfit)
    }

    @Test
    fun `should persist closed position`() {

        val position = createPosition()

        flushAndClear()

        val restored = assertNotNull(
            repository.findById(position.id)
        )

        restored.sell(
            BigDecimal("5"),
            BigDecimal("120")
        )

        repository.save(restored)

        flushAndClear()

        val updated = assertNotNull(
            repository.findById(position.id)
        )

        assertTrue(updated.isClosed())

        assertDecimal("0", updated.quantity)
        assertDecimal("0", updated.averagePrice)
        assertDecimal("0", updated.totalCost())
        assertDecimal("100", updated.realizedProfit)
    }

    @Test
    fun `should preserve decimal precision`() {

        val position = Position(
            portfolioId = portfolio.id,
            assetId = asset.id
        )

        position.buy(
            BigDecimal("0.000123456789"),
            BigDecimal("47150.12345678")
        )

        repository.save(position)

        flushAndClear()

        val saved = assertNotNull(
            repository.findById(position.id)
        )

        assertDecimal(
            "0.000123456789",
            saved.quantity
        )

        assertDecimal(
            "47150.12345678",
            saved.averagePrice
        )

        assertEquals(
            0,
            position.totalCost().compareTo(saved.totalCost())
        )
    }

    @Test
    fun `should find all positions by portfolio`() {

        val first = createPosition()

        val anotherAsset = assetRepository.save(
            Asset(
                name = "Test Ethereum",
                ticker = UUID.randomUUID().toString().take(12)
            )
        )

        val second = Position(
            portfolioId = portfolio.id,
            assetId = anotherAsset.id
        )

        second.buy(
            BigDecimal("2"),
            BigDecimal("200")
        )

        repository.save(second)

        flushAndClear()

        val positions = repository.findAllByPortfolioId(
            portfolio.id
        )

        assertEquals(2, positions.size)

        assertTrue(positions.any { it.id == first.id })
        assertTrue(positions.any { it.id == second.id })
    }

    @Test
    fun `should return empty list for portfolio without positions`() {

        assertTrue(
            repository.findAllByPortfolioId(
                portfolio.id
            ).isEmpty()
        )
    }

    @Test
    fun `should reject duplicate position for same portfolio and asset`() {

        createPosition()

        flushAndClear()

        val duplicate = Position(
            portfolioId = portfolio.id,
            assetId = asset.id
        )

        duplicate.buy(
            BigDecimal.ONE,
            BigDecimal("100")
        )

        assertFailsWith<PersistenceException> {

            repository.save(duplicate)

            entityManager.flush()
        }
    }
}