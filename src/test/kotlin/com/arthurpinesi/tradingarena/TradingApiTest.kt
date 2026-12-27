package com.arthurpinesi.tradingarena

import com.arthurpinesi.tradingarena.application.port.out.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.http.MediaType
import java.util.UUID
import kotlin.test.assertNotNull

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(
    classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD
)
class TradingApiTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var agentRepository: AgentRepository

    @Autowired
    private lateinit var portfolioRepository: PortfolioRepository

    @Autowired
    private lateinit var assetRepository: AssetRepository

    private fun portfolioId(): UUID {

        val agent = agentRepository.findAll()
            .first { it.name == "Kaori" }

        return assertNotNull(
            portfolioRepository.findByAgentId(agent.id)
        ).id
    }

    private fun assetId(): UUID =
        assertNotNull(
            assetRepository.findByTicker("BTC")
        ).id

    private fun tradeBody(quantity: String): String =
        """
        {
            "portfolioId": "${portfolioId()}",
            "assetId": "${assetId()}",
            "quantity": $quantity
        }
        """.trimIndent()

    @Test
    fun `should list agents`() {

        mockMvc.get("/api/agents")
            .andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(3) }
                jsonPath("$[0].name") { value("Kaori") }
                jsonPath("$[1].name") { value("Suzuka")
                jsonPath("$[2].name") { value("Yuki") }
            }
    }

        @Test
        fun `should list agents`() {
            mockMvc.get("/api/agents")
                .andExpect {
                    status { isOk() }
                    jsonPath("$.length()") { value(3) }
                    jsonPath("$[0].name") { value("Kaori") }
                    jsonPath("$[1].name") { value("Suzuka") }
                    jsonPath("$[2].name") { value("Yuki") }
                }
        }

    @Test
    fun `should list portfolios`() {

        mockMvc.get("/api/portfolios")
            .andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(2) }
            }
    }

    @Test
    fun `should retrieve portfolio`() {

        mockMvc.get("/api/portfolios/${portfolioId()}")
            .andExpect {
                status { isOk() }
                jsonPath("$.balance") { value(1000.0) }
            }
    }

    @Test
    fun `should return not found for unknown portfolio`() {

        mockMvc.get("/api/portfolios/${UUID.randomUUID()}")
            .andExpect {
                status { isNotFound() }
                jsonPath("$.status") { value(404) }
            }
    }

    @Test
    fun `should execute buy order`() {

        mockMvc.post("/api/trades/buy") {
            contentType = MediaType.APPLICATION_JSON
            content = tradeBody("0.005")
        }.andExpect {
            status { isCreated() }
            jsonPath("$.side") { value("BUY") }
            jsonPath("$.totalAmount") { value(450.0) }
        }

        mockMvc.get("/api/portfolios/${portfolioId()}")
            .andExpect {
                status { isOk() }
                jsonPath("$.balance") { value(550.0) }
            }
    }

    @Test
    fun `should execute sell order`() {

        mockMvc.post("/api/trades/buy") {
            contentType = MediaType.APPLICATION_JSON
            content = tradeBody("0.005")
        }.andExpect {
            status { isCreated() }
        }

        mockMvc.post("/api/trades/sell") {
            contentType = MediaType.APPLICATION_JSON
            content = tradeBody("0.002")
        }.andExpect {
            status { isCreated() }
            jsonPath("$.side") { value("SELL") }
            jsonPath("$.totalAmount") { value(180.0) }
        }

        mockMvc.get("/api/portfolios/${portfolioId()}")
            .andExpect {
                status { isOk() }
                jsonPath("$.balance") { value(730.0) }
            }
    }

    @Test
    fun `should reject insufficient balance`() {

        mockMvc.post("/api/trades/buy") {
            contentType = MediaType.APPLICATION_JSON
            content = tradeBody("1")
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") {
                value("Insufficient balance")
            }
        }
    }

    @Test
    fun `should reject invalid quantity`() {

        mockMvc.post("/api/trades/buy") {
            contentType = MediaType.APPLICATION_JSON
            content = tradeBody("-1")
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `should reject malformed request`() {

        mockMvc.post("/api/trades/buy") {
            contentType = MediaType.APPLICATION_JSON
            content = "{invalid"
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `should retrieve portfolio positions`() {

        mockMvc.post("/api/trades/buy") {
            contentType = MediaType.APPLICATION_JSON
            content = tradeBody("0.005")
        }.andExpect {
            status { isCreated() }
        }

        mockMvc.get(
            "/api/portfolios/${portfolioId()}/positions"
        ).andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].quantity") { value(0.005) }
            jsonPath("$[0].marketValue") { value(450.0) }
        }
    }

    @Test
    fun `should retrieve trade history`() {

        mockMvc.post("/api/trades/buy") {
            contentType = MediaType.APPLICATION_JSON
            content = tradeBody("0.005")
        }.andExpect {
            status { isCreated() }
        }

        mockMvc.get("/api/trades") {
            param("portfolioId", portfolioId().toString())
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].side") { value("BUY") }
        }
    }
}
}