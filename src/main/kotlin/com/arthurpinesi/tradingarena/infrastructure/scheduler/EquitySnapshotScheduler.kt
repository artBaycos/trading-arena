package com.arthurpinesi.tradingarena.infrastructure.scheduler

import com.arthurpinesi.tradingarena.application.service.EquitySnapshotService
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Profile
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
@Profile("postgres & live")
@ConditionalOnProperty(prefix = "arena.equity", name = ["enabled"], havingValue = "true")
class EquitySnapshotScheduler(private val service: EquitySnapshotService) {
    private val logger = LoggerFactory.getLogger(javaClass)
    @Scheduled(cron = "0 */5 * * * *", zone = "UTC")
    fun capture() {
        try { logger.info("Equity snapshots saved: {}", service.capture()) }
        catch (ex: Exception) { logger.error("Equity capture failed", ex) }
    }
}
