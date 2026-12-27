package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.application.port.out.MarketHistoryProvider
import com.arthurpinesi.tradingarena.domain.MarketHistory
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class MarketHistoryService(
    private val assetRepository: AssetRepository,
    private val marketHistoryProvider: MarketHistoryProvider,
    private val clock: Clock = Clock.systemUTC()
) {

    private data class CacheKey(
        val assetId: UUID,
        val hours: Int
    )

    private data class CacheEntry(
        val history: MarketHistory,
        val expiresAt: Instant
    )

    private val cache =
        ConcurrentHashMap<CacheKey, CacheEntry>()

    fun getHistory(
        ticker: String,
        hours: Int = 24
    ): MarketHistory? {

        require(hours in 1..168) {
            "Hours must be between 1 and 168"
        }

        val normalizedTicker =
            ticker.trim().uppercase(Locale.ROOT)

        val asset = assetRepository
            .findByTicker(normalizedTicker)
            ?: throw NoSuchElementException(
                "Asset not found: $normalizedTicker"
            )

        val key = CacheKey(
            assetId = asset.id,
            hours = hours
        )

        val entry = cache.compute(key) { _, current ->

            val now = clock.instant()

            if (
                current != null &&
                now.isBefore(current.expiresAt)
            ) {
                current
            } else {

                val history = marketHistoryProvider
                    .getHistory(asset.id, hours)

                history?.let {

                    require(it.assetId == asset.id)
                    require(it.candles.size == hours)

                    val nextCandleClose = it.latest()
                        .closeTime
                        .plusMillis(1)
                        .plusSeconds(3600)

                    val expiresAt = minOf(
                        clock.instant().plus(
                            Duration.ofMinutes(5)
                        ),
                        nextCandleClose
                    )

                    CacheEntry(
                        history = it,
                        expiresAt = expiresAt
                    )
                }
            }
        }

        return entry?.history
    }
}