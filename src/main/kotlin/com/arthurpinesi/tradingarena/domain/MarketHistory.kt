package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

class MarketHistory(
    val assetId: UUID,
    candles: List<MarketCandle>
) {

    val candles: List<MarketCandle> =
        candles.sortedBy { it.openTime }

    init {
        require(this.candles.isNotEmpty())
        require(this.candles.all { it.assetId == assetId })

        require(
            this.candles.zipWithNext().all { (a, b) ->
                b.openTime == a.openTime.plusSeconds(3600)
            }
        ) {
            "Candles must be consecutive hourly candles"
        }

        require(this.candles.all {
            it.closeTime == it.openTime
                .plusSeconds(3600)
                .minusMillis(1)
        })
    }

    fun changePercent(hours: Int): BigDecimal? {

        require(hours > 0)

        if (candles.size < hours) {
            return null
        }

        val initialPrice =
            candles[candles.size - hours].open

        val finalPrice =
            candles.last().close

        return finalPrice
            .subtract(initialPrice)
            .multiply(BigDecimal("100"))
            .divide(
                initialPrice,
                4,
                RoundingMode.HALF_UP
            )
    }

    fun totalVolume(): BigDecimal =
        candles.fold(BigDecimal.ZERO) { total, candle ->
            total.add(candle.volume)
        }

    fun latest(): MarketCandle =
        candles.last()
}