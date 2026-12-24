package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.adapter

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.domain.Asset
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.AssetEntity
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository.JpaAssetRepository
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
@Profile("postgres")
class PostgresAssetRepository(
    private val repository: JpaAssetRepository
) : AssetRepository {

    override fun save(asset: Asset): Asset =
        repository.save(
            AssetEntity(
                id = asset.id,
                name = asset.name,
                ticker = asset.ticker
            )
        ).toDomain()

    override fun findById(id: UUID): Asset? =
        repository.findById(id)
            .orElse(null)
            ?.toDomain()

    override fun findByTicker(ticker: String): Asset? =
        repository.findByTicker(ticker)?.toDomain()

    override fun findAll(): List<Asset> =
        repository.findAll().map { it.toDomain() }

    private fun AssetEntity.toDomain(): Asset =
        Asset(
            id = id,
            name = name,
            ticker = ticker
        )
}