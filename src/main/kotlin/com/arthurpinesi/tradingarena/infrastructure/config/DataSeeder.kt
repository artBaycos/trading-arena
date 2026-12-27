package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.*
import com.arthurpinesi.tradingarena.infrastructure.market.SimulatedMarketDataProvider
import com.arthurpinesi.tradingarena.infrastructure.market.binance.BinanceMarketDataProvider
import org.slf4j.LoggerFactory
import org.springframework.boot.CommandLineRunner
import org.springframework.stereotype.Component
import java.math.BigDecimal

@Component
class DataSeeder(
    private val agentRepository: AgentRepository,
    private val assetRepository: AssetRepository,
    private val portfolioRepository: PortfolioRepository,
    private val marketDataProvider: MarketDataProvider
) : CommandLineRunner {

    private val logger =
        LoggerFactory.getLogger(javaClass)

    override fun run(vararg args: String?) {

        initializeAgent("Kaori")
        initializeAgent("Yuki")
        initializeAgent("Suzuka")

        initializeAsset(
            "Bitcoin",
            "BTC",
            BigDecimal("90000.00")
        )

        initializeAsset(
            "Ethereum",
            "ETH",
            BigDecimal("3500.00")
        )

        if (marketDataProvider is BinanceMarketDataProvider) {
            marketDataProvider.refreshQuotes()
        }

        logger.info("Trading Arena initialized")
    }

    private fun initializeAgent(name: String) {

        val agent = agentRepository.findAll()
            .firstOrNull { it.name == name }
            ?: agentRepository.save(
                Agent(name = name)
            )

        val existingPortfolio =
            portfolioRepository.findByAgentId(agent.id)

        if (existingPortfolio == null) {

            portfolioRepository.save(
                Portfolio(
                    agentId = agent.id,
                    initialBalance = BigDecimal("1000.00")
                )
            )

            logger.info(
                "Portfolio created for agent: {}",
                name
            )

        } else {

            logger.info(
                "Portfolio already exists for agent: {}",
                name
            )
        }

        logger.info("Agent initialized: {}", name)
    }

    private fun initializeAsset(
        name: String,
        ticker: String,
        price: BigDecimal
    ) {

        val asset = assetRepository.findByTicker(ticker)
            ?: assetRepository.save(
                Asset(
                    name = name,
                    ticker = ticker
                )
            )

        if (marketDataProvider is SimulatedMarketDataProvider) {

            marketDataProvider.updatePrice(
                asset.id,
                price
            )
        }

        logger.info("Asset initialized: {}", ticker)
    }
}