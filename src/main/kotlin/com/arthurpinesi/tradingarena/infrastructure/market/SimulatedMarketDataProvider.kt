package com.arthurpinesi.tradingarena.infrastructure.market

import com.arthurpinesi.tradingarena.application.port.out.MarketDataProvider
import com.arthurpinesi.tradingarena.domain.MarketQuote
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class SimulatedMarketDataProvider : MarketDataProvider {

    private val quotes =
        ConcurrentHashMap<UUID, MarketQuote>()

    fun updatePrice(
        assetId: UUID,
        price: BigDecimal
    ) {
        quotes[assetId] = MarketQuote(
            assetId = assetId,
            price = price,
            high = price,
            low = price,
            timestamp = Instant.now()
        )
    }

    override fun getQuote(assetId: UUID): MarketQuote? {
        return quotes[assetId]
    }
}