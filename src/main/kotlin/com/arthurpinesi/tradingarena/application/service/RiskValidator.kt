package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.domain.*

class RiskValidator {

    fun validate(
        context: AgentContext,
        decision: AgentDecision
    ) {

        require(decision.agentId == context.agentId) {
            "Decision belongs to another agent"
        }

        require(decision.roundId == context.roundId) {
            "Decision belongs to another round"
        }

        val assetId = decision.assetId

        if (assetId != null) {
            require(context.getAsset(assetId) != null) {
                "Asset not available"
            }
        }

        if (decision.action == AgentAction.HOLD) {
            return
        }

        val tradingAssetId = requireNotNull(assetId)

        val quote = requireNotNull(
            context.marketSnapshot.getQuote(tradingAssetId)
        ) {
            "Market quote unavailable"
        }

        when (decision.action) {

            AgentAction.BUY -> {

                val totalAmount =
                    decision.quantity.multiply(quote.price)

                require(
                    context.portfolio.balance >= totalAmount
                ) {
                    "Insufficient balance"
                }
            }

            AgentAction.SELL -> {

                val position = requireNotNull(
                    context.portfolio.getPosition(tradingAssetId)
                ) {
                    "Position not found"
                }

                require(
                    position.quantity >= decision.quantity
                ) {
                    "Insufficient quantity"
                }
            }

            AgentAction.HOLD -> Unit
        }
    }
}