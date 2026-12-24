package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.domain.Asset
import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID
import kotlin.test.*

class PostgresAssetRepositoryTest : PostgresIntegrationTest() {

    @Autowired
    private lateinit var repository: AssetRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    @Test
    fun `should persist an asset`() {

        val asset = Asset(
            name = "Solana",
            ticker = "SOL"
        )

        val saved = repository.save(asset)

        flushAndClear()

        assertEquals(asset.id, saved.id)
        assertEquals(asset.name, saved.name)
        assertEquals(asset.ticker, saved.ticker)

        assertEquals(
            asset,
            repository.findById(asset.id)
        )
    }

    @Test
    fun `should find asset by id`() {

        val asset = repository.save(
            Asset(
                name = "Solana",
                ticker = "SOL"
            )
        )

        flushAndClear()

        val found = repository.findById(asset.id)

        assertNotNull(found)
        assertEquals(asset.id, found.id)
        assertEquals("SOL", found.ticker)
    }

    @Test
    fun `should return null when asset id does not exist`() {

        assertNull(
            repository.findById(UUID.randomUUID())
        )
    }

    @Test
    fun `should find asset by ticker`() {

        val asset = repository.save(
            Asset(
                name = "Solana",
                ticker = "SOL"
            )
        )

        flushAndClear()

        val found = repository.findByTicker("SOL")

        assertNotNull(found)
        assertEquals(asset.id, found.id)
        assertEquals("Solana", found.name)
    }

    @Test
    fun `should return null when ticker does not exist`() {

        assertNull(
            repository.findByTicker("UNKNOWN")
        )
    }

    @Test
    fun `should find all assets`() {

        val first = repository.save(
            Asset(name = "Solana", ticker = "SOL")
        )

        val second = repository.save(
            Asset(name = "Cardano", ticker = "ADA")
        )

        flushAndClear()

        val assets = repository.findAll()

        assertTrue(assets.any { it.id == first.id })
        assertTrue(assets.any { it.id == second.id })
    }

    @Test
    fun `should update existing asset`() {

        val asset = repository.save(
            Asset(
                name = "Original Name",
                ticker = "SOL"
            )
        )

        flushAndClear()

        repository.save(
            asset.copy(name = "Solana")
        )

        flushAndClear()

        val updated = repository.findById(asset.id)

        assertNotNull(updated)
        assertEquals("Solana", updated.name)
        assertEquals("SOL", updated.ticker)
    }

    @Test
    fun `should reject duplicated tickers`() {

        repository.save(
            Asset(
                name = "Solana",
                ticker = "SOL"
            )
        )

        flushAndClear()

        assertFailsWith<jakarta.persistence.PersistenceException> {

            repository.save(
                Asset(
                    name = "Another Solana",
                    ticker = "SOL"
                )
            )

            entityManager.flush()
        }
    }
}