package com.arthurpinesi.tradingarena.infrastructure.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {

    @Bean
    fun tradingArenaOpenAPI(): OpenAPI {
        return OpenAPI()
            .info(
                Info()
                    .title("Trading Arena API")
                    .version("0.2.0")
                    .description(
                        """
                        Multi-agent autonomous paper trading platform.

                        Agents:
                        - Kaori (OpenAI)
                        - Yuki (Meta AI)
                        - Suzuka (xAI)

                        All financial operations are simulated.
                        """.trimIndent()
                    )
                    .contact(
                        Contact()
                            .name("Arthur Pinesi")
                            .url("https://github.com/artBaycos/trading-arena")
                    )
            )
    }
}