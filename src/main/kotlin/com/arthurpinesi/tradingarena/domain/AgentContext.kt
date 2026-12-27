package com.arthurpinesi.tradingarena.domain

import java.util.UUID

class AgentContext(
    val agentId: UUID,
    val agentName: String,
    val marketSnapshot: MarketSnapshot,
    val portfolio: PortfolioSnapshot,
    assets: List<Asset>
) {

    private val assetsById =
        assets.associateBy { it.id }

    init {
        require(agentName.isNotBlank()) {
            "Agent name cannot be blank"
        }

        require(portfolio.agentId == agentId) {
            "Portfolio does not belong to agent"
        }

        require(assetsById.size == assets.size) {
            "Context cannot contain duplicated assets"
        }

        require(
            assetsById.keys ==
                    marketSnapshot.getQuotes()
                        .map { it.assetId }
                        .toSet()
        ) {
            "Assets must match market snapshot"
        }

        require(
            portfolio.getPositions().all { position ->
                val asset = assetsById[position.assetId]
                val quote = marketSnapshot.getQuote(
                    position.assetId
                )

                asset != null &&
                        asset.ticker == position.ticker &&
                        quote != null &&
                        quote.price.compareTo(
                            position.currentPrice
                        ) == 0
            }
        ) {
            "Portfolio positions must match market snapshot"
        }
    }

    val roundId: UUID
        get() = marketSnapshot.roundId

    fun getAssets(): List<Asset> {
        return assetsById.values.toList()
    }

    fun getAsset(assetId: UUID): Asset? {
        return assetsById[assetId]
    }

    fun getAssetByTicker(ticker: String): Asset? {
        return assetsById.values.firstOrNull {
            it.ticker.equals(ticker, ignoreCase = true)
        }
    }
}