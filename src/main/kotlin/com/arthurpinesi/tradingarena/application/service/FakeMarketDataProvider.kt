package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.port.out.MarketDataProvider
import com.arthurpinesi.tradingarena.domain.MarketQuote
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class FakeMarketDataProvider : MarketDataProvider {

    private val quotes = ConcurrentHashMap<UUID, MarketQuote>()

    fun setQuote(quote: MarketQuote) {
        quotes[quote.assetId] = quote
    }

    override fun getQuote(assetId: UUID): MarketQuote? {
        return quotes[assetId]
    }
}