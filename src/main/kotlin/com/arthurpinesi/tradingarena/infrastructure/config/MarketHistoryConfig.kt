package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.application.port.out.MarketHistoryProvider
import com.arthurpinesi.tradingarena.infrastructure.market.binance.BinanceMarketHistoryProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.web.client.RestClient

@Configuration
class MarketHistoryConfig {

    @Bean
    @Profile("live")
    fun binanceMarketHistoryProvider(
        assetRepository: AssetRepository,
        @Value("\${arena.market.base-url:https://api.binance.com}")
        baseUrl: String
    ): MarketHistoryProvider {

        val factory = SimpleClientHttpRequestFactory()

        factory.setConnectTimeout(3000)
        factory.setReadTimeout(5000)

        val restClient = RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(factory)
            .build()

        return BinanceMarketHistoryProvider(
            restClient,
            assetRepository
        )
    }
}