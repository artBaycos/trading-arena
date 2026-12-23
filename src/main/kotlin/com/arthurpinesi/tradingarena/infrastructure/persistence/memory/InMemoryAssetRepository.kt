package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.domain.Asset
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class InMemoryAssetRepository : AssetRepository {

    private val assets = ConcurrentHashMap<UUID, Asset>()

    override fun save(asset: Asset): Asset {
        assets[asset.id] = asset
        return asset
    }

    override fun findById(id: UUID): Asset? {
        return assets[id]
    }

    override fun findByTicker(ticker: String): Asset? {
        return assets.values.firstOrNull {
            it.ticker == ticker
        }
    }

    override fun findAll(): List<Asset> {
        return assets.values.toList()
    }

}