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
    private val portfolioRepository: PortfolioRepository,
    private val assetRepository: AssetRepository,
    private val marketDataProvider: MarketDataProvider
) : CommandLineRunner {

    private val logger =
        LoggerFactory.getLogger(DataSeeder::class.java)

    override fun run(vararg args: String) {

        if (agentRepository.findAll().isEmpty()) {

            initializeAgent("Kaori") //gpt
            initializeAgent("Muse") //meta IA
            initializeAgent("Suzuka") //gork
        }

        createAsset("Bitcoin", "BTC", "90000.00")
        createAsset("Ethereum", "ETH", "3500.00")

        if (marketDataProvider is BinanceMarketDataProvider) {
            marketDataProvider.refreshQuotes()
        }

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
            "Agent created: {} | Balance: {}",
            agent.name,
            portfolio.balance
        )
    }

    private fun createAsset(
        name: String,
        ticker: String,
        simulatedPrice: String
    ) {

        val asset = assetRepository.findByTicker(ticker)
            ?: assetRepository.save(
                Asset(
                    name = name,
                    ticker = ticker
                )
            )

        if (
            marketDataProvider
                    is SimulatedMarketDataProvider
        ) {
            marketDataProvider.updatePrice(
                asset.id,
                BigDecimal(simulatedPrice)
            )
        }

        logger.info("Asset initialized: {}", ticker)
    }
    private fun initializeAgent(name: String) {

        val agent = agentRepository.findAll()
            .firstOrNull { it.name == name }
            ?: agentRepository.save(Agent(name = name))

        if (portfolioRepository.findByAgentId(agent.id) == null) {

            portfolioRepository.save(
                Portfolio(
                    agentId = agent.id,
                    initialBalance = BigDecimal("1000.00")
                )
            )
        }
    }
}