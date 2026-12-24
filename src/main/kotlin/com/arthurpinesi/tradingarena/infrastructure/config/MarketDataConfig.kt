package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.infrastructure.market.SimulatedMarketDataProvider
import com.arthurpinesi.tradingarena.infrastructure.market.binance.BinanceMarketDataProvider
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.web.client.RestClient
import java.time.Duration

@Configuration
@EnableScheduling
class MarketDataConfig {

    @Bean
    @Profile("!live")
    fun simulatedMarketDataProvider():
            SimulatedMarketDataProvider =
        SimulatedMarketDataProvider()

    @Bean
    @Profile("live")
    fun binanceMarketDataProvider(
        assetRepository: AssetRepository,
        meterRegistry: MeterRegistry,
        @Value("\${arena.market.base-url}")
        baseUrl: String,
        @Value("\${arena.market.max-age-seconds:90}")
        maxAgeSeconds: Long
    ): BinanceMarketDataProvider {

        val requestFactory =
            SimpleClientHttpRequestFactory().apply {
                setConnectTimeout(3000)
                setReadTimeout(5000)
            }

        val restClient = RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(requestFactory)
            .build()

        return BinanceMarketDataProvider(
            restClient = restClient,
            assetRepository = assetRepository,
            meterRegistry = meterRegistry,
            maxQuoteAge = Duration.ofSeconds(
                maxAgeSeconds
            )
        )
    }
}