package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.command.TradeCommand
import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.*
import java.util.UUID

class AgentEngine(
    private val contextService: AgentContextService,
    private val riskValidator: RiskValidator,
    private val tradeService: TradeService,
    private val decisionRepository: DecisionRepository,
    private val transactionExecutor: TransactionExecutor
) {

    fun execute(
        agentId: UUID,
        marketSnapshot: MarketSnapshot,
        strategy: AgentStrategy
    ): DecisionResult = executeGuarded(agentId, marketSnapshot, strategy) {}

    /**
     * The persistent scheduler supplies a guard that checks its database session
     * and snapshot validity after the model responds, before persisting anything.
     */
    @Synchronized
    fun executeGuarded(
        agentId: UUID,
        marketSnapshot: MarketSnapshot,
        strategy: AgentStrategy,
        beforePersist: () -> Unit
    ): DecisionResult {

        val existing = decisionRepository
            .findByAgentIdAndRoundId(
                agentId,
                marketSnapshot.roundId
            )

        if (existing != null) {
            return existing
        }

        val context = contextService.createContext(
            agentId,
            marketSnapshot
        )

        val decision = strategy.decide(context)

        require(decision.agentId == agentId) {
            "Invalid decision agent"
        }

        require(decision.roundId == marketSnapshot.roundId) {
            "Invalid decision round"
        }

        beforePersist()
        try {
            riskValidator.validate(context, decision)
        } catch (exception: IllegalArgumentException) {

            return decisionRepository.save(
                DecisionResult(
                    decision = decision,
                    status = DecisionStatus.REJECTED,
                    executionError = exception.message
                        ?: "Risk validation failed"
                )
            )
        }

        if (decision.action == AgentAction.HOLD) {

            return decisionRepository.save(
                DecisionResult(
                    decision = decision,
                    status = DecisionStatus.HELD
                )
            )
        }

        return try {

            transactionExecutor.execute {

                decisionRepository.save(
                    DecisionResult(
                        decision = decision,
                        status = DecisionStatus.PENDING
                    )
                )

                val command = TradeCommand(
                    portfolioId = context.portfolio.portfolioId,
                    assetId = requireNotNull(decision.assetId),
                    quantity = decision.quantity
                )

                val trade = when (decision.action) {

                    AgentAction.BUY ->
                        tradeService.buy(command)

                    AgentAction.SELL ->
                        tradeService.sell(command)

                    AgentAction.HOLD ->
                        error("Unexpected HOLD execution")
                }

                decisionRepository.save(
                    DecisionResult(
                        decision = decision,
                        status = DecisionStatus.EXECUTED,
                        tradeId = trade.id
                    )
                )
            }

        } catch (exception: IllegalArgumentException) {

            decisionRepository.save(
                DecisionResult(
                    decision = decision,
                    status = DecisionStatus.REJECTED,
                    executionError = exception.message
                        ?: "Trade rejected"
                )
            )

        } catch (exception: Exception) {

            // Check whether the transaction actually committed.
            val persisted = decisionRepository
                .findByAgentIdAndRoundId(
                    agentId,
                    marketSnapshot.roundId
                )

            persisted ?: decisionRepository.save(
                DecisionResult(
                    decision = decision,
                    status = DecisionStatus.FAILED,
                    executionError = "Trade execution failed"
                )
            )
        }
    }
}
