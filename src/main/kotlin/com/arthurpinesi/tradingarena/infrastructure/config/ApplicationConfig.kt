package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.TradeService
import com.arthurpinesi.tradingarena.infrastructure.persistence.memory.*
import com.arthurpinesi.tradingarena.infrastructure.market.SimulatedMarketDataProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
class ApplicationConfig {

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
    @Profile("!postgres")
    fun agentRepository(): AgentRepository =
        InMemoryAgentRepository()

    @Bean
    @Profile("!postgres")
    fun assetRepository(): AssetRepository =
        InMemoryAssetRepository()
}




