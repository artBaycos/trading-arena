package com.arthurpinesi.tradingarena.infrastructure.market.binance

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.application.port.out.MarketHistoryProvider
import com.arthurpinesi.tradingarena.domain.MarketCandle
import com.arthurpinesi.tradingarena.domain.MarketHistory
import com.fasterxml.jackson.databind.JsonNode
import org.slf4j.LoggerFactory
import org.springframework.web.client.RestClient
import java.time.Clock
import java.time.Instant
import java.util.UUID

class BinanceMarketHistoryProvider(
    private val restClient: RestClient,
    private val assetRepository: AssetRepository,
    private val clock: Clock = Clock.systemUTC()
) : MarketHistoryProvider {

    private val logger =
        LoggerFactory.getLogger(javaClass)

    override fun getHistory(
        assetId: UUID,
        hours: Int
    ): MarketHistory? {

        require(hours in 1..999)

        val asset = assetRepository.findById(assetId)
            ?: return null

        val symbol = "${asset.ticker}USDT"

        return try {

            val now = clock.instant()

            val response = restClient.get()
                .uri(
                    "/api/v3/klines" +
                            "?symbol={symbol}" +
                            "&interval=1h" +
                            "&limit={limit}",
                    symbol,
                    hours + 1
                )
                .retrieve()
                .body(JsonNode::class.java)
                ?: return null

            require(response.isArray)

            val candles = response.map { row ->

                require(row.isArray && row.size() >= 7)

                MarketCandle(
                    assetId = assetId,
                    openTime = Instant.ofEpochMilli(
                        row[0].asLong()
                    ),
                    open = row[1].asText().toBigDecimal(),
                    high = row[2].asText().toBigDecimal(),
                    low = row[3].asText().toBigDecimal(),
                    close = row[4].asText().toBigDecimal(),
                    volume = row[5].asText().toBigDecimal(),
                    closeTime = Instant.ofEpochMilli(
                        row[6].asLong()
                    )
                )
            }
                .filter { it.closeTime.isBefore(now) }
                .sortedBy { it.openTime }
                .takeLast(hours)

            if (candles.size != hours) {
                logger.warn(
                    "Insufficient market history for {}",
                    symbol
                )
                return null
            }

            val history = MarketHistory(
                assetId = assetId,
                candles = candles
            )

            require(
                history.latest().closeTime
                    .plusMillis(1)
                    .plusSeconds(3600)
                    .isAfter(now)
            ) {
                "Market history is stale"
            }

            logger.debug(
                "Loaded {} candles for {}",
                candles.size,
                symbol
            )

            history

        } catch (exception: Exception) {

            logger.warn(
                "Failed to load market history for {}: {}",
                symbol,
                exception.message
            )

            null
        }
    }
}