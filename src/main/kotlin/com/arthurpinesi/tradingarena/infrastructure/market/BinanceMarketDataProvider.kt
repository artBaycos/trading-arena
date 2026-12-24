package com.arthurpinesi.tradingarena.infrastructure.market.binance

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.application.port.out.MarketDataProvider
import com.arthurpinesi.tradingarena.domain.MarketQuote
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.web.client.RestClient
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class BinanceMarketDataProvider(
    private val restClient: RestClient,
    private val assetRepository: AssetRepository,
    private val meterRegistry: MeterRegistry,
    private val maxQuoteAge: Duration = Duration.ofSeconds(90),
    private val clock: Clock = Clock.systemUTC()
) : MarketDataProvider {

    private val logger =
        LoggerFactory.getLogger(
            BinanceMarketDataProvider::class.java
        )

    private val quotes =
        ConcurrentHashMap<UUID, MarketQuote>()

    override fun getQuote(assetId: UUID): MarketQuote? {

        val quote = quotes[assetId] ?: return null

        if (isExpired(quote)) {
            return null
        }

        return quote
    }

    @Scheduled(
        fixedDelayString = "\${arena.market.refresh-ms:30000}"
    )
    fun refreshQuotes() {

        assetRepository.findAll().forEach { asset ->

            val symbol = "${asset.ticker}USDT"

            val sample = Timer.start(meterRegistry)

            try {

                val response = restClient.get()
                    .uri(
                        "/api/v3/ticker/24hr?symbol={symbol}",
                        symbol
                    )
                    .retrieve()
                    .body(BinanceTickerResponse::class.java)
                    ?: error("Empty market response")

                require(response.symbol == symbol) {
                    "Unexpected market symbol"
                }

                val quote = MarketQuote(
                    assetId = asset.id,
                    price = response.lastPrice,
                    high = response.highPrice,
                    low = response.lowPrice,
                    timestamp = Instant.ofEpochMilli(
                        response.closeTime
                    )
                )

                require(!isExpired(quote)) {
                    "Expired or invalid market quote"
                }

                quotes[asset.id] = quote

                meterRegistry.counter(
                    "arena.market.refresh.success",
                    "asset", asset.ticker
                ).increment()

                logger.debug(
                    "Quote updated: {} = {}",
                    symbol,
                    quote.price
                )

            } catch (exception: Exception) {

                meterRegistry.counter(
                    "arena.market.refresh.failure",
                    "asset", asset.ticker
                ).increment()

                logger.warn(
                    "Failed to refresh {}: {}",
                    symbol,
                    exception.message
                )

            } finally {

                sample.stop(
                    meterRegistry.timer(
                        "arena.market.refresh.duration",
                        "asset", asset.ticker
                    )
                )
            }
        }
    }

    private fun isExpired(quote: MarketQuote): Boolean {

        val now = clock.instant()

        return quote.timestamp.isBefore(
            now.minus(maxQuoteAge)
        ) || quote.timestamp.isAfter(
            now.plusSeconds(5)
        )
    }
}