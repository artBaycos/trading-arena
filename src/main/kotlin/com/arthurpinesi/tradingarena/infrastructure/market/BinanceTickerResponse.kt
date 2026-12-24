package com.arthurpinesi.tradingarena.infrastructure.market.binance

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.math.BigDecimal

@JsonIgnoreProperties(ignoreUnknown = true)
data class BinanceTickerResponse(
    val symbol: String,
    val lastPrice: BigDecimal,
    val highPrice: BigDecimal,
    val lowPrice: BigDecimal,
    val closeTime: Long
)