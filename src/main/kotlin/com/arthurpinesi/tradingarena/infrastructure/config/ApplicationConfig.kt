package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.service.AgentContextService
import com.arthurpinesi.tradingarena.application.service.MarketSnapshotService
import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.TradeService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import com.arthurpinesi.tradingarena.application.service.RiskValidator
import com.arthurpinesi.tradingarena.application.service.AgentEngine
import org.springframework.beans.factory.ObjectProvider
import com.arthurpinesi.tradingarena.application.port.out.MarketHistoryProvider
import com.arthurpinesi.tradingarena.application.service.MarketHistoryService
import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import org.springframework.context.annotation.Profile

@Configuration
class ApplicationConfig {
    @Bean
    fun agentEngine(
        contextService: AgentContextService,
        riskValidator: RiskValidator,
        tradeService: TradeService,
        decisionRepository: DecisionRepository,
        transactionExecutor: TransactionExecutor
    ): AgentEngine {

        return AgentEngine(
            contextService,
            riskValidator,
            tradeService,
            decisionRepository,
            transactionExecutor
        )
    }

    @Bean
    @Profile("live")
    fun marketHistoryService(
        assetRepository: AssetRepository,
        marketHistoryProvider: MarketHistoryProvider
    ): MarketHistoryService =
        MarketHistoryService(
            assetRepository,
            marketHistoryProvider
        )

    @Bean
    fun riskValidator(): RiskValidator {
        return RiskValidator()
    }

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
        marketDataProvider: MarketDataProvider,
        marketHistoryProvider: ObjectProvider<MarketHistoryProvider>
    ): MarketSnapshotService {

        return MarketSnapshotService(
            assetRepository = assetRepository,
            marketDataProvider = marketDataProvider,
            marketHistoryProvider = marketHistoryProvider.getIfAvailable()
        )
    }

    @Bean
    fun agentContextService(
        agentRepository: AgentRepository,
        assetRepository: AssetRepository,
        portfolioRepository: PortfolioRepository,
        positionRepository: PositionRepository,
        transactionExecutor: TransactionExecutor,
        decisionRepository: DecisionRepository
    ): AgentContextService {

        return AgentContextService(
            agentRepository = agentRepository,
            assetRepository = assetRepository,
            portfolioRepository = portfolioRepository,
            positionRepository = positionRepository,
            transactionExecutor = transactionExecutor,
            decisionRepository = decisionRepository
        )
    }
}