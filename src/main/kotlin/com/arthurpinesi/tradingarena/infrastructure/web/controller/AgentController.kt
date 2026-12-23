package com.arthurpinesi.tradingarena.infrastructure.web.controller

import com.arthurpinesi.tradingarena.application.port.out.AgentRepository
import com.arthurpinesi.tradingarena.infrastructure.web.dto.AgentResponse
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/agents")
class AgentController(
    private val agentRepository: AgentRepository
) {

    @GetMapping
    fun findAll(): List<AgentResponse> =
        agentRepository.findAll()
            .sortedBy { it.name }
            .map {
                AgentResponse(
                    id = it.id,
                    name = it.name
                )
            }
}