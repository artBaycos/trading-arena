package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.service.MarketSnapshotService
import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.TradeService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ApplicationConfig {

    @Bean
    fun tradeService(
        assetRepository: AssetRepository,
        portfolioRepository: PortfolioRepository,
        positionRepository: PositionRepository,
        tradeRepository: TradeRepository,
        marketDataProvider: MarketDataProvider,
        transactionExecutor: TransactionExecutor
    ): TradeService {

        return TradeService(
            assetRepository,
            portfolioRepository,
            positionRepository,
            tradeRepository,
            marketDataProvider,
            transactionExecutor
        )
    }

    @Bean
    fun marketSnapshotService(
        assetRepository: AssetRepository,
        marketDataProvider: MarketDataProvider
    ): MarketSnapshotService {
        return MarketSnapshotService(
            assetRepository,
            marketDataProvider
        )
    }
}