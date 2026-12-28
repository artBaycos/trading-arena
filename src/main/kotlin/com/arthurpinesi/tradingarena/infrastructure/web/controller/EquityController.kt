package com.arthurpinesi.tradingarena.infrastructure.web.controller

import com.arthurpinesi.tradingarena.application.port.out.EquitySnapshotRepository
import com.arthurpinesi.tradingarena.domain.EquitySnapshot
import org.springframework.context.annotation.Profile
import org.springframework.web.bind.annotation.*
import java.time.Instant
import java.time.Duration
import java.util.UUID

@RestController
@Profile("postgres")
@RequestMapping("/api/equity")
class EquityController(private val repository: EquitySnapshotRepository) {
    @GetMapping
    fun find(@RequestParam(required = false) agentId: UUID?,
        @RequestParam(required = false) from: Instant?,
        @RequestParam(required = false) to: Instant?): List<EquitySnapshot> {
        val end = to ?: Instant.now()
        val start = from ?: end.minus(Duration.ofDays(7))
        require(start.isBefore(end) && Duration.between(start, end) <= Duration.ofDays(31)) {
            "Equity period must be positive and at most 31 days"
        }
        return repository.find(agentId, start, end)
    }
}
