package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.application.port.out.MarketDataProvider
import com.arthurpinesi.tradingarena.application.port.out.MarketHistoryProvider
import com.arthurpinesi.tradingarena.domain.MarketSnapshot
import org.slf4j.LoggerFactory
import java.time.Clock

class MarketSnapshotService(
    private val assetRepository: AssetRepository,
    private val marketDataProvider: MarketDataProvider,
    private val clock: Clock = Clock.systemUTC(),
    private val marketHistoryProvider: MarketHistoryProvider? = null
) {

    private val logger =
        LoggerFactory.getLogger(javaClass)

    fun capture(): MarketSnapshot {

        val assets = assetRepository.findAll()
            .sortedBy { it.ticker }

        check(assets.isNotEmpty()) {
            "No assets available for market snapshot"
        }

        val histories = assets.mapNotNull { asset ->

            val history = marketHistoryProvider
                ?.getHistory(asset.id, 24)

            if (history == null &&
                marketHistoryProvider != null
            ) {
                logger.warn(
                    "Market history unavailable for {}",
                    asset.ticker
                )
            }

            history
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
            timestamp = clock.instant(),
            histories = histories
        )
    }
}