package com.arthurpinesi.tradingarena.infrastructure.agent.llm

import com.fasterxml.jackson.databind.ObjectMapper
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import java.util.concurrent.TimeUnit
import kotlin.test.*

class LlmClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: LlmClient

    private val mapper = ObjectMapper()

    @BeforeEach
    fun setup() {
        server = MockWebServer()
        server.start()

        client = LlmClient(
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            apiKey = "test-api-key",
            model = "test-model",
            extraParameters = mapOf(
                "max_completion_tokens" to 1000
            )
        )
    }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    private fun enqueue(
        body: String,
        status: Int = 200
    ) {
        server.enqueue(
            MockResponse()
                .setResponseCode(status)
                .setHeader(
                    "Content-Type",
                    "application/json"
                )
                .setBody(body)
        )
    }

    private fun validResponse(
        content: String = "HOLD",
        finishReason: String = "stop"
    ): String {

        return mapper.writeValueAsString(
            mapOf(
                "model" to "test-model-version",
                "choices" to listOf(
                    mapOf(
                        "finish_reason" to finishReason,
                        "message" to mapOf(
                            "content" to content
                        )
                    )
                ),
                "usage" to mapOf(
                    "prompt_tokens" to 100,
                    "completion_tokens" to 50,
                    "total_tokens" to 150
                )
            )
        )
    }

    @Test
    fun `should return response content`() {

        enqueue(validResponse("BUY"))

        val response = client.complete(
            "System prompt",
            "User prompt"
        )

        assertEquals("BUY", response.content)
    }

    @Test
    fun `should return model reported by provider`() {

        enqueue(validResponse())

        val response = client.complete(
            "System",
            "User"
        )

        assertEquals(
            "test-model-version",
            response.model
        )
    }

    @Test
    fun `should return token usage`() {

        enqueue(validResponse())

        val response = client.complete(
            "System",
            "User"
        )

        assertEquals(100L, response.usage.inputTokens)
        assertEquals(50L, response.usage.outputTokens)
        assertEquals(150L, response.usage.totalTokens)
    }

    @Test
    fun `should measure request latency`() {

        enqueue(validResponse())

        val response = client.complete(
            "System",
            "User"
        )

        assertTrue(response.usage.latencyMs >= 0)
    }

    @Test
    fun `should send authorization header`() {

        enqueue(validResponse())

        client.complete("System", "User")

        val request = assertNotNull(
            server.takeRequest(2, TimeUnit.SECONDS)
        )

        assertEquals(
            "Bearer test-api-key",
            request.getHeader("Authorization")
        )
    }

    @Test
    fun `should send correct endpoint and method`() {

        enqueue(validResponse())

        client.complete("System", "User")

        val request = assertNotNull(
            server.takeRequest(2, TimeUnit.SECONDS)
        )

        assertEquals("POST", request.method)

        assertEquals(
            "/v1/chat/completions",
            request.path
        )
    }

    @Test
    fun `should send model messages and extra parameters`() {

        enqueue(validResponse())

        client.complete(
            "System instructions",
            "Market context"
        )

        val request = assertNotNull(
            server.takeRequest(2, TimeUnit.SECONDS)
        )

        val body = mapper.readTree(
            request.body.readUtf8()
        )

        assertEquals(
            "test-model",
            body["model"].asText()
        )

        assertEquals(
            1000,
            body["max_completion_tokens"].asInt()
        )

        val messages = body["messages"]

        assertEquals(2, messages.size())

        assertEquals(
            "system",
            messages[0]["role"].asText()
        )

        assertEquals(
            "System instructions",
            messages[0]["content"].asText()
        )

        assertEquals(
            "user",
            messages[1]["role"].asText()
        )

        assertEquals(
            "Market context",
            messages[1]["content"].asText()
        )
    }

    @Test
    fun `should reject truncated response`() {

        enqueue(
            validResponse(
                finishReason = "length"
            )
        )

        assertFailsWith<IllegalStateException> {
            client.complete("System", "User")
        }
    }

    @Test
    fun `should reject empty content`() {

        enqueue(validResponse(""))

        assertFailsWith<IllegalStateException> {
            client.complete("System", "User")
        }
    }

    @Test
    fun `should reject missing choices`() {

        enqueue(
            """
            {
                "model": "test-model",
                "choices": []
            }
            """.trimIndent()
        )

        assertFailsWith<IllegalStateException> {
            client.complete("System", "User")
        }
    }

    @Test
    fun `should handle missing usage and model`() {

        enqueue(
            """
            {
                "choices": [
                    {
                        "finish_reason": "stop",
                        "message": {
                            "content": "HOLD"
                        }
                    }
                ]
            }
            """.trimIndent()
        )

        val response = client.complete(
            "System",
            "User"
        )

        assertEquals("test-model", response.model)
        assertEquals(-1L, response.usage.inputTokens)
        assertEquals(-1L, response.usage.outputTokens)
        assertEquals(-1L, response.usage.totalTokens)
    }

    @Test
    fun `should propagate unauthorized error`() {

        enqueue(
            """{"error":"Invalid API key"}""",
            401
        )

        assertFailsWith<HttpClientErrorException.Unauthorized> {
            client.complete("System", "User")
        }
    }

    @Test
    fun `should propagate rate limit error`() {

        enqueue(
            """{"error":"Rate limit exceeded"}""",
            429
        )

        assertFailsWith<HttpClientErrorException.TooManyRequests> {
            client.complete("System", "User")
        }
    }

    @Test
    fun `should propagate provider unavailable error`() {

        enqueue(
            """{"error":"Service unavailable"}""",
            503
        )

        assertFailsWith<HttpServerErrorException.ServiceUnavailable> {
            client.complete("System", "User")
        }
    }
}