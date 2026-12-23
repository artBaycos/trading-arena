package com.arthurpinesi.tradingarena.infrastructure.web.controller

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.Portfolio
import com.arthurpinesi.tradingarena.infrastructure.web.dto.*
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/portfolios")
class PortfolioController(
    private val portfolioRepository: PortfolioRepository,
    private val positionRepository: PositionRepository,
    private val marketDataProvider: MarketDataProvider
) {

    @GetMapping
    fun findAll(): List<PortfolioResponse> =
        portfolioRepository.findAll()
            .map { it.toResponse() }

    @GetMapping("/{id}")
    fun findById(
        @PathVariable id: UUID
    ): PortfolioResponse =
        getPortfolio(id).toResponse()

    @GetMapping("/{id}/positions")
    fun findPositions(
        @PathVariable id: UUID
    ): List<PositionResponse> {

        getPortfolio(id)

        return positionRepository
            .findAllByPortfolioId(id)
            .map { position ->

                val price = marketDataProvider
                    .getQuote(position.assetId)?.price

                PositionResponse(
                    id = position.id,
                    assetId = position.assetId,
                    quantity = position.quantity,
                    averagePrice = position.averagePrice,
                    realizedProfit = position.realizedProfit,
                    currentPrice = price,
                    marketValue = price?.let {
                        position.marketValue(it)
                    },
                    unrealizedProfit = price?.let {
                        position.unrealizedProfit(it)
                    }
                )
            }
    }

    private fun getPortfolio(id: UUID): Portfolio =
        portfolioRepository.findById(id)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Portfolio not found"
            )

    private fun Portfolio.toResponse() =
        PortfolioResponse(
            id = id,
            agentId = agentId,
            balance = balance
        )
}