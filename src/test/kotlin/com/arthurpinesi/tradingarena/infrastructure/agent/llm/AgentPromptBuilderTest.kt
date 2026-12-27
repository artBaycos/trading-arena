package com.arthurpinesi.tradingarena.infrastructure.agent.llm

import com.arthurpinesi.tradingarena.domain.AgentContext

class AgentPromptBuilder {

    fun systemPrompt(context: AgentContext): String =
        """
        You are ${context.agentName}, an autonomous trading agent
        participating in the Trading Arena competition.

        This is a paper trading simulation.
        No real money is involved.

        Your objective is to maximize portfolio equity over time.
        You are free to develop your own trading strategy.

        Rules:
        - Allowed actions: BUY, SELL or HOLD.
        - Return exactly one decision per round.
        - No leverage or short selling.
        - Never exceed available cash or position quantity.
        - Quantity represents asset units, not USDT.
        - Use only the provided market information.
        - Never invent missing market data.
        - Historical candles represent completed hourly periods.
        - Current prices may differ from the latest candle close.
        - HOLD is a valid decision.
        - Confidence must be between 0 and 1.

        Return only a valid JSON object:

        {
          "action": "BUY",
          "ticker": "BTC",
          "quantity": 0.001,
          "confidence": 0.75,
          "reasoning": "Your reasoning in Portuguese"
        }

        For HOLD, use ticker null and quantity 0.
        Keep reasoning under 100 words.
        """.trimIndent()

    fun userPrompt(context: AgentContext): String =
        buildString {

            val snapshot = context.marketSnapshot
            val portfolio = context.portfolio

            appendLine("MARKET SNAPSHOT")
            appendLine("Timestamp: ${snapshot.timestamp}")
            appendLine("Currency: USDT")
            appendLine()

            context.getAssets()
                .sortedBy { it.ticker }
                .forEach { asset ->

                    val quote = requireNotNull(
                        snapshot.getQuote(asset.id)
                    )

                    appendLine("Asset: ${asset.ticker}")
                    appendLine("Current price: ${quote.price}")
                    appendLine("24h high: ${quote.high}")
                    appendLine("24h low: ${quote.low}")

                    val history =
                        snapshot.getHistory(asset.id)

                    if (history != null) {

                        appendLine(
                            "1h change: ${history.changePercent(1)}%"
                        )

                        appendLine(
                            "4h change: ${history.changePercent(4)}%"
                        )

                        appendLine(
                            "24h change: ${history.changePercent(24)}%"
                        )

                        appendLine(
                            "Total candle volume: ${history.totalVolume()}"
                        )

                        appendLine(
                            "Closed hourly candles, oldest first:"
                        )

                        appendLine(
                            "UTC,Open,High,Low,Close,Volume"
                        )

                        history.candles.forEach { candle ->

                            appendLine(
                                listOf(
                                    candle.openTime,
                                    candle.open.toPlainString(),
                                    candle.high.toPlainString(),
                                    candle.low.toPlainString(),
                                    candle.close.toPlainString(),
                                    candle.volume.toPlainString()
                                ).joinToString(",")
                            )
                        }

                    } else {

                        appendLine(
                            "Historical candles unavailable."
                        )
                    }

                    appendLine()
                }

            appendLine("PORTFOLIO")
            appendLine("Available balance: ${portfolio.balance}")
            appendLine("Total equity: ${portfolio.totalEquity}")
            appendLine("Realized profit: ${portfolio.realizedProfit}")
            appendLine("Unrealized profit: ${portfolio.unrealizedProfit}")
            appendLine()

            appendLine("OPEN POSITIONS")

            val positions = portfolio.getPositions()

            if (positions.isEmpty()) {
                appendLine("No open positions.")
            }

            positions.forEach { position ->

                appendLine("Asset: ${position.ticker}")
                appendLine("Quantity: ${position.quantity}")
                appendLine("Average price: ${position.averagePrice}")
                appendLine("Market value: ${position.marketValue}")
                appendLine("Unrealized profit: ${position.unrealizedProfit}")
                appendLine()
            }

            appendLine("Make your trading decision now.")
        }
}