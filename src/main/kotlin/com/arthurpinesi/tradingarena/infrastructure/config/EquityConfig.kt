package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.EquitySnapshotService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
@Profile("postgres")
class EquityConfig {
    @Bean
    fun equitySnapshotService(portfolios: PortfolioRepository, positions: PositionRepository,
        assets: AssetRepository, market: MarketDataProvider, repository: EquitySnapshotRepository,
        transactions: TransactionExecutor) = EquitySnapshotService(portfolios, positions, assets,
        market, repository, transactions)
}
