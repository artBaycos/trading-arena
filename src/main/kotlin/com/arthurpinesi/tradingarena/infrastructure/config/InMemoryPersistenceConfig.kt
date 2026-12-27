package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.infrastructure.persistence.memory.*
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
@Profile("!postgres")
class InMemoryPersistenceConfig {

    @Bean
    fun agentRepository(): AgentRepository =
        InMemoryAgentRepository()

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
    fun transactionExecutor(): TransactionExecutor =
        InMemoryTransactionExecutor()

    @Bean
    fun decisionRepository(): DecisionRepository {
        return InMemoryDecisionRepository()
    }
}