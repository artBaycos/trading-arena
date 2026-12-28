package com.arthurpinesi.tradingarena.infrastructure.scheduler

import com.arthurpinesi.tradingarena.application.port.out.AgentRepository
import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.application.service.AgentEngine
import com.arthurpinesi.tradingarena.application.service.MarketSnapshotService
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
@Profile("!postgres")
@ConditionalOnProperty(
    prefix = "arena.trading",
    name = ["enabled"],
    havingValue = "true"
)
class TradingScheduler(
    private val agentRepository: AgentRepository,
    private val marketSnapshotService: MarketSnapshotService,
    private val agentEngine: AgentEngine,
    private val agentStrategy: AgentStrategy
) {

    private val logger =
        LoggerFactory.getLogger(javaClass)

    @Scheduled(
        fixedDelayString =
        "\${arena.trading.interval-ms:900000}",
        initialDelayString =
        "\${arena.trading.initial-delay-ms:10000}"
    )
    fun executeRound() {

        try {

            val snapshot =
                marketSnapshotService.capture()

            val agents = agentRepository.findAll()
                .sortedBy { it.name }

            logger.info(
                "========== ROUND {} ==========",
                snapshot.roundId
            )

            snapshot.getQuotes().forEach { quote ->

                logger.info(
                    "Market quote: {} = {}",
                    quote.assetId,
                    quote.price
                )
            }

            agents.forEach { agent ->

                try {

                    val result = agentEngine.execute(
                        agentId = agent.id,
                        marketSnapshot = snapshot,
                        strategy = agentStrategy
                    )

                    logger.info(
                        "Agent: {} | Action: {} | Status: {} | Confidence: {}",
                        agent.name,
                        result.decision.action,
                        result.status,
                        result.decision.confidence
                    )

                    logger.info(
                        "Agent: {} | Reasoning: {}",
                        agent.name,
                        result.decision.reasoning
                    )

                } catch (exception: Exception) {

                    logger.error(
                        "Agent execution failed: ${agent.name}",
                        exception
                    )
                }
            }

            logger.info(
                "========== ROUND COMPLETED {} ==========",
                snapshot.roundId
            )

        } catch (exception: Exception) {

            logger.error(
                "Trading round failed",
                exception
            )
        }
    }
}
