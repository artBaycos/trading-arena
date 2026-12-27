package com.arthurpinesi.tradingarena

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.TradeService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.math.BigDecimal
import kotlin.test.*

@SpringBootTest
class TradingArenaApplicationTest {

    @Autowired
    private lateinit var agentRepository: AgentRepository

    @Autowired
    private lateinit var portfolioRepository: PortfolioRepository

    @Autowired
    private lateinit var assetRepository: AssetRepository

    @Autowired
    private lateinit var marketDataProvider: MarketDataProvider

    @Autowired
    private lateinit var tradeService: TradeService

    @Test
    fun `should load application context`() {
        assertNotNull(tradeService)
    }

    @Test
    fun `should initialize two agents`() {

        val agents = agentRepository.findAll()

        assertEquals(3, agents.size)

        assertEquals(
            setOf("Kaori", "Muse", "Suzuka"),
            agents.map { it.name }.toSet()
        )
    }

    @Test
    fun `should initialize two portfolios`() {

        assertEquals(
            3,
            portfolioRepository.findAll().size
        )
    }

    @Test
    fun `should initialize agents with equal balance`() {

        agentRepository.findAll().forEach { agent ->

            val portfolio = assertNotNull(
                portfolioRepository.findByAgentId(agent.id)
            )

            assertEquals(
                0,
                BigDecimal("1000.00")
                    .compareTo(portfolio.balance)
            )
        }
    }

    @Test
    fun `should initialize market assets`() {

        val assets = assetRepository.findAll()

        assertEquals(
            setOf("BTC", "ETH"),
            assets.map { it.ticker }.toSet()
        )
    }

    @Test
    fun `should provide initial market quotes`() {

        val bitcoin = assertNotNull(
            assetRepository.findByTicker("BTC")
        )

        val ethereum = assertNotNull(
            assetRepository.findByTicker("ETH")
        )

        val btcQuote = assertNotNull(
            marketDataProvider.getQuote(bitcoin.id)
        )

        val ethQuote = assertNotNull(
            marketDataProvider.getQuote(ethereum.id)
        )

        assertEquals(
            0,
            BigDecimal("90000.00")
                .compareTo(btcQuote.price)
        )

        assertEquals(
            0,
            BigDecimal("3500.00")
                .compareTo(ethQuote.price)
        )
    }
}