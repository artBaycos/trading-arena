package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.*
import com.arthurpinesi.tradingarena.infrastructure.market.SimulatedMarketDataProvider
import org.slf4j.LoggerFactory
import org.springframework.boot.CommandLineRunner
import org.springframework.stereotype.Component
import java.math.BigDecimal

@Component
class DataSeeder(
    private val agentRepository: AgentRepository,
    private val portfolioRepository: PortfolioRepository,
    private val assetRepository: AssetRepository,
    private val marketDataProvider: SimulatedMarketDataProvider
) : CommandLineRunner {

    private val logger =
        LoggerFactory.getLogger(DataSeeder::class.java)

    override fun run(vararg args: String) {

        if (agentRepository.findAll().isNotEmpty()) {
            return
        }

        logger.info("Initializing Trading Arena")

        createAgent("Kaori")
        createAgent("Muse")

        createAsset("Bitcoin", "BTC", "90000.00")
        createAsset("Ethereum", "ETH", "3500.00")

        logger.info("Trading Arena initialized")
    }

    private fun createAgent(name: String) {

        val agent = agentRepository.save(
            Agent(name = name)
        )

        val portfolio = portfolioRepository.save(
            Portfolio(
                agentId = agent.id,
                initialBalance = BigDecimal("1000.00")
            )
        )

        logger.info(
            "Agent created: {} | Portfolio: {} | Balance: {}",
            agent.name,
            portfolio.id,
            portfolio.balance
        )
    }

    private fun createAsset(
        name: String,
        ticker: String,
        price: String
    ) {

        val asset = assetRepository.save(
            Asset(
                name = name,
                ticker = ticker
            )
        )

        marketDataProvider.updatePrice(
            asset.id,
            BigDecimal(price)
        )

        logger.info(
            "Asset created: {} | Simulated price: {}",
            ticker,
            price
        )
    }
}