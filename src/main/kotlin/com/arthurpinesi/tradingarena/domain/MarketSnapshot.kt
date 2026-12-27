package com.arthurpinesi.tradingarena.domain

import java.time.Instant
import java.util.UUID

class MarketSnapshot(
    quotes: List<MarketQuote>,
    val timestamp: Instant = Instant.now(),
    val roundId: UUID = UUID.randomUUID()
) {
    private val quotesByAsset = quotes.associateBy { it.assetId }

    init {
        require(quotes.isNotEmpty()) {
            "Market snapshot cannot be empty"
        }

        require(quotesByAsset.size == quotes.size) {
            "Market snapshot cannot contain duplicated assets"
        }
    }

    fun getQuote(assetId: UUID): MarketQuote? =
        quotesByAsset[assetId]

    fun getQuotes(): List<MarketQuote> =
        quotesByAsset.values.toList()

    fun containsAsset(assetId: UUID): Boolean =
        quotesByAsset.containsKey(assetId)

    fun size(): Int = quotesByAsset.size
}