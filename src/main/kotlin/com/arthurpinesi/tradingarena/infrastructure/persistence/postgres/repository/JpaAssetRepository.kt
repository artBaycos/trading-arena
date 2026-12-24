package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository

import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.AssetEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface JpaAssetRepository : JpaRepository<AssetEntity, UUID> {

    fun findByTicker(ticker: String): AssetEntity?
}