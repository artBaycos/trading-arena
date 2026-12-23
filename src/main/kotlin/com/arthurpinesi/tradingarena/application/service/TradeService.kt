package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.command.TradeCommand
import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.*
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class TradeService(
    private val assetRepository: AssetRepository,
    private val portfolioRepository: PortfolioRepository,
    private val positionRepository: PositionRepository,
    private val tradeRepository: TradeRepository,
    private val marketDataProvider: MarketDataProvider
) {

    private val locks = ConcurrentHashMap<UUID, ReentrantLock>()

    fun buy(command: TradeCommand): Trade {
        val quote = getValidQuote(command.assetId)

        return withPortfolioLock(command.portfolioId) {

            val portfolio = requireNotNull(
                portfolioRepository.findById(command.portfolioId)
            ) {
                "Portfolio not found"
            }

            val totalAmount = command.quantity.multiply(quote.price)

            require(portfolio.balance >= totalAmount) {
                "Insufficient balance"
            }

            val position = positionRepository
                .findByPortfolioIdAndAssetId(
                    command.portfolioId,
                    command.assetId
                ) ?: Position(
                portfolioId = command.portfolioId,
                assetId = command.assetId
            )

            val trade = Trade(
                portfolioId = portfolio.id,
                assetId = command.assetId,
                side = TradeSide.BUY,
                quantity = command.quantity,
                price = quote.price
            )

            portfolio.debit(totalAmount)
            position.buy(command.quantity, quote.price)

            portfolioRepository.save(portfolio)
            positionRepository.save(position)
            tradeRepository.save(trade)
        }
    }

    fun sell(command: TradeCommand): Trade {
        val quote = getValidQuote(command.assetId)

        return withPortfolioLock(command.portfolioId) {

            val portfolio = requireNotNull(
                portfolioRepository.findById(command.portfolioId)
            ) {
                "Portfolio not found"
            }

            val position = requireNotNull(
                positionRepository.findByPortfolioIdAndAssetId(
                    command.portfolioId,
                    command.assetId
                )
            ) {
                "Position not found"
            }

            require(position.quantity >= command.quantity) {
                "Insufficient asset quantity"
            }

            val totalAmount = command.quantity.multiply(quote.price)

            val profit = position.sell(
                command.quantity,
                quote.price
            )

            val trade = Trade(
                portfolioId = portfolio.id,
                assetId = command.assetId,
                side = TradeSide.SELL,
                quantity = command.quantity,
                price = quote.price,
                realizedProfit = profit
            )

            portfolio.credit(totalAmount)

            portfolioRepository.save(portfolio)
            positionRepository.save(position)
            tradeRepository.save(trade)
        }
    }

    private fun getValidQuote(assetId: UUID): MarketQuote {

        requireNotNull(assetRepository.findById(assetId)) {
            "Asset not found"
        }

        val quote = requireNotNull(
            marketDataProvider.getQuote(assetId)
        ) {
            "Market quote unavailable"
        }

        require(quote.assetId == assetId) {
            "Market quote does not match requested asset"
        }

        return quote
    }

    private fun <T> withPortfolioLock(
        portfolioId: UUID,
        action: () -> T
    ): T {

        val lock = locks.computeIfAbsent(portfolioId) {
            ReentrantLock()
        }

        return lock.withLock {
            action()
        }
    }
}