package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.infrastructure.agent.HoldStrategy
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class AgentStrategyConfig {

    @Bean
    fun agentStrategy(): AgentStrategy {
        return HoldStrategy()
    }
}