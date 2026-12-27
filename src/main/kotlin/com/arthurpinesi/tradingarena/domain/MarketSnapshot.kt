package com.arthurpinesi.tradingarena.domain

import java.time.Instant
import java.util.UUID

class MarketSnapshot(
    quotes: List<MarketQuote>,
    val timestamp: Instant = Instant.now(),
    val roundId: UUID = UUID.randomUUID(),
    histories: List<MarketHistory> = emptyList()
) {

    private val quotesByAsset =
        quotes.associateBy { it.assetId }

    private val historiesByAsset =
        histories.associateBy { it.assetId }

    init {
        require(quotes.isNotEmpty()) {
            "Market snapshot cannot be empty"
        }

        require(quotesByAsset.size == quotes.size) {
            "Duplicate asset quotes"
        }

        require(historiesByAsset.size == histories.size) {
            "Duplicate asset histories"
        }

        require(historiesByAsset.keys.all {
            quotesByAsset.containsKey(it)
        }) {
            "Market history without corresponding quote"
        }

        require(histories.all {
            it.latest().closeTime.isBefore(timestamp)
        }) {
            "Market history contains future candles"
        }
    }

    fun getQuote(assetId: UUID): MarketQuote? =
        quotesByAsset[assetId]

    fun getQuotes(): List<MarketQuote> =
        quotesByAsset.values.toList()

    fun containsAsset(assetId: UUID): Boolean =
        quotesByAsset.containsKey(assetId)

    fun size(): Int =
        quotesByAsset.size

    fun getHistory(assetId: UUID): MarketHistory? =
        historiesByAsset[assetId]

    fun getHistories(): List<MarketHistory> =
        historiesByAsset.values.toList()

    fun hasHistory(assetId: UUID): Boolean =
        historiesByAsset.containsKey(assetId)

    fun hasCompleteHistory(): Boolean =
        historiesByAsset.keys == quotesByAsset.keys
}