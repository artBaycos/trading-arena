package com.arthurpinesi.tradingarena.infrastructure.web.controller

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.infrastructure.web.dto.AssetResponse
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/assets")
class AssetController(
    private val assetRepository: AssetRepository,
    private val marketDataProvider: MarketDataProvider
) {

    @GetMapping
    fun findAll(): List<AssetResponse> =
        assetRepository.findAll()
            .sortedBy { it.ticker }
            .map { asset ->

                val quote =
                    marketDataProvider.getQuote(asset.id)

                AssetResponse(
                    id = asset.id,
                    name = asset.name,
                    ticker = asset.ticker,
                    price = quote?.price
                )
            }
}