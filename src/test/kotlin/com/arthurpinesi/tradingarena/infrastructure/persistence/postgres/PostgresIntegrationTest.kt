package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.containers.PostgreSQLContainer

@SpringBootTest
@ActiveProfiles("postgres")
@Transactional
abstract class PostgresIntegrationTest {

    companion object {

        private val postgres =
            PostgreSQLContainer<Nothing>("postgres:17-alpine")
                .apply {
                    withDatabaseName("trading_arena_test")
                    withUsername("arena_test")
                    withPassword("arena_test")
                    start()
                }

        @JvmStatic
        @DynamicPropertySource
        fun configureProperties(
            registry: DynamicPropertyRegistry
        ) {
            registry.add("spring.datasource.url") {
                postgres.jdbcUrl
            }

            registry.add("spring.datasource.username") {
                postgres.username
            }

            registry.add("spring.datasource.password") {
                postgres.password
            }
        }
    }
}