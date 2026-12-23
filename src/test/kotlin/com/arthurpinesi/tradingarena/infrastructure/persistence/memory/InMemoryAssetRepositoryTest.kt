package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.domain.Asset
import java.util.UUID
import kotlin.test.*

class InMemoryAssetRepositoryTest {

    private val repository = InMemoryAssetRepository()

    @Test
    fun `should save and retrieve asset by id`() {
        val asset = Asset(name = "Bitcoin", ticker = "BTC")

        repository.save(asset)

        assertEquals(asset, repository.findById(asset.id))
    }

    @Test
    fun `should find asset by ticker`() {
        val asset = Asset(name = "Bitcoin", ticker = "BTC")

        repository.save(asset)

        assertEquals(asset, repository.findByTicker("BTC"))
    }

    @Test
    fun `should return null for unknown id`() {
        assertNull(repository.findById(UUID.randomUUID()))
    }

    @Test
    fun `should return null for unknown ticker`() {
        assertNull(repository.findByTicker("UNKNOWN"))
    }

    @Test
    fun `should return all assets`() {
        val bitcoin = Asset(name = "Bitcoin", ticker = "BTC")
        val ethereum = Asset(name = "Ethereum", ticker = "ETH")

        repository.save(bitcoin)
        repository.save(ethereum)

        assertEquals(
            setOf(bitcoin, ethereum),
            repository.findAll().toSet()
        )
    }

    @Test
    fun `should return empty list when no assets exist`() {
        assertTrue(repository.findAll().isEmpty())
    }

    @Test
    fun `should update existing asset without duplication`() {
        val asset = Asset(name = "Bitcoin", ticker = "BTC")

        repository.save(asset)

        val updated = asset.copy(name = "Bitcoin Updated")

        repository.save(updated)

        assertEquals(updated, repository.findById(asset.id))
        assertEquals(1, repository.findAll().size)
    }
}