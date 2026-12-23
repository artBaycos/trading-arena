package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.TradeService
import com.arthurpinesi.tradingarena.infrastructure.persistence.memory.*
import com.arthurpinesi.tradingarena.infrastructure.market.SimulatedMarketDataProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ApplicationConfig {

    @Bean
    fun assetRepository(): AssetRepository =
        InMemoryAssetRepository()

    @Bean
    fun portfolioRepository(): PortfolioRepository =
        InMemoryPortfolioRepository()

    @Bean
    fun positionRepository(): PositionRepository =
        InMemoryPositionRepository()

    @Bean
    fun tradeRepository(): TradeRepository =
        InMemoryTradeRepository()

    @Bean
    fun marketDataProvider(): SimulatedMarketDataProvider =
        SimulatedMarketDataProvider()

    @Bean
    fun tradeService(
        assetRepository: AssetRepository,
        portfolioRepository: PortfolioRepository,
        positionRepository: PositionRepository,
        tradeRepository: TradeRepository,
        marketDataProvider: MarketDataProvider
    ): TradeService =
        TradeService(
            assetRepository,
            portfolioRepository,
            positionRepository,
            tradeRepository,
            marketDataProvider
        )
    @Bean
    fun agentRepository(): AgentRepository =
        InMemoryAgentRepository()
}