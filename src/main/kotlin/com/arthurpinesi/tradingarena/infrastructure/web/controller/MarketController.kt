package com.arthurpinesi.tradingarena.infrastructure.web.controller

import com.arthurpinesi.tradingarena.application.service.MarketHistoryService
import com.arthurpinesi.tradingarena.infrastructure.web.dto.MarketCandleResponse
import com.arthurpinesi.tradingarena.infrastructure.web.dto.MarketHistoryResponse
import org.springframework.beans.factory.ObjectProvider
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException
import java.util.Locale

@RestController
@RequestMapping("/api/market")
class MarketController(
    private val historyServiceProvider:
    ObjectProvider<MarketHistoryService>
) {

    @GetMapping("/{ticker}/candles")
    fun getCandles(
        @PathVariable ticker: String,
        @RequestParam(defaultValue = "24") hours: Int
    ): MarketHistoryResponse {

        if (hours !in 1..168) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Hours must be between 1 and 168"
            )
        }

        val historyService =
            historyServiceProvider.getIfAvailable()
                ?: throw ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Market history provider unavailable"
                )

        val history = try {

            historyService.getHistory(ticker, hours)

        } catch (exception: NoSuchElementException) {

            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                exception.message
            )

        } ?: throw ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Market history unavailable"
        )

        return MarketHistoryResponse(
            assetId = history.assetId,
            ticker = ticker.trim()
                .uppercase(Locale.ROOT),
            interval = "1h",
            hours = history.candles.size,
            change1h = history.changePercent(1),
            change4h = history.changePercent(4),
            change24h = history.changePercent(24),
            totalVolume = history.totalVolume(),
            candles = history.candles.map { candle ->

                MarketCandleResponse(
                    openTime = candle.openTime,
                    closeTime = candle.closeTime,
                    open = candle.open,
                    high = candle.high,
                    low = candle.low,
                    close = candle.close,
                    volume = candle.volume
                )
            }
        )
    }
}