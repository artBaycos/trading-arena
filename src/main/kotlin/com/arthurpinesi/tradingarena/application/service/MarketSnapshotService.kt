package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.application.port.out.MarketDataProvider
import com.arthurpinesi.tradingarena.domain.MarketSnapshot
import java.time.Clock

class MarketSnapshotService(
    private val assetRepository: AssetRepository,
    private val marketDataProvider: MarketDataProvider,
    private val clock: Clock = Clock.systemUTC()
) {

    fun capture(): MarketSnapshot {

        val assets = assetRepository.findAll()
            .sortedBy { it.ticker }

        check(assets.isNotEmpty()) {
            "No assets available for market snapshot"
        }

        val quotes = assets.map { asset ->

            val quote = checkNotNull(
                marketDataProvider.getQuote(asset.id)
            ) {
                "Market quote unavailable for ${asset.ticker}"
            }

            check(quote.assetId == asset.id) {
                "Invalid market quote for ${asset.ticker}"
            }

            quote
        }

        return MarketSnapshot(
            quotes = quotes,
            timestamp = clock.instant()
        )
    }
}