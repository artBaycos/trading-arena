package com.arthurpinesi.tradingarena.infrastructure.web.controller

import com.arthurpinesi.tradingarena.application.command.TradeCommand
import com.arthurpinesi.tradingarena.application.port.out.TradeRepository
import com.arthurpinesi.tradingarena.application.service.TradeService
import com.arthurpinesi.tradingarena.domain.Trade
import com.arthurpinesi.tradingarena.infrastructure.web.dto.*
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/trades")
class TradeController(
    private val tradeService: TradeService,
    private val tradeRepository: TradeRepository
) {

    @GetMapping
    fun findAll(
        @RequestParam(required = false)
        portfolioId: UUID?
    ): List<TradeResponse> {

        val trades = if (portfolioId != null) {
            tradeRepository
                .findAllByPortfolioId(portfolioId)
        } else {
            tradeRepository.findAll()
        }

        return trades.map { it.toResponse() }
    }

    @PostMapping("/buy")
    @ResponseStatus(HttpStatus.CREATED)
    fun buy(
        @RequestBody request: TradeRequest
    ): TradeResponse =
        tradeService
            .buy(request.toCommand())
            .toResponse()

    @PostMapping("/sell")
    @ResponseStatus(HttpStatus.CREATED)
    fun sell(
        @RequestBody request: TradeRequest
    ): TradeResponse =
        tradeService
            .sell(request.toCommand())
            .toResponse()

    private fun TradeRequest.toCommand() =
        TradeCommand(
            portfolioId = portfolioId,
            assetId = assetId,
            quantity = quantity
        )

    private fun Trade.toResponse() =
        TradeResponse(
            id = id,
            portfolioId = portfolioId,
            assetId = assetId,
            side = side.name,
            quantity = quantity,
            price = price,
            totalAmount = totalAmount,
            realizedProfit = realizedProfit,
            timestamp = timestamp
        )
}