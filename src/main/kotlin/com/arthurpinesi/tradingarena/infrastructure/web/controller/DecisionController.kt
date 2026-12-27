package com.arthurpinesi.tradingarena.infrastructure.web.controller

import com.arthurpinesi.tradingarena.application.port.out.DecisionRepository
import com.arthurpinesi.tradingarena.domain.DecisionResult
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/decisions")
class DecisionController(
    private val decisionRepository: DecisionRepository
) {

    @GetMapping
    fun findAll(
        @RequestParam(required = false)
        agentId: UUID?,

        @RequestParam(required = false)
        roundId: UUID?
    ): List<DecisionResult> {

        val results = when {

            agentId != null && roundId != null ->
                listOfNotNull(
                    decisionRepository
                        .findByAgentIdAndRoundId(
                            agentId,
                            roundId
                        )
                )

            agentId != null ->
                decisionRepository.findAllByAgentId(
                    agentId
                )

            roundId != null ->
                decisionRepository.findAllByRoundId(
                    roundId
                )

            else ->
                decisionRepository.findAll()
        }

        return results.sortedByDescending {
            it.decision.timestamp
        }
    }
}