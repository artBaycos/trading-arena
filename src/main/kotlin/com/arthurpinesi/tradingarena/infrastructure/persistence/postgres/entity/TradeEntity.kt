package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity

import com.arthurpinesi.tradingarena.domain.TradeSide
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "trades")
open class TradeEntity(

    @Id
    open var id: UUID = UUID.randomUUID(),

    @Column(name = "portfolio_id", nullable = false)
    open var portfolioId: UUID = UUID.randomUUID(),

    @Column(name = "asset_id", nullable = false)
    open var assetId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 4)
    open var side: TradeSide = TradeSide.BUY,

    @Column(nullable = false, columnDefinition = "NUMERIC")
    open var quantity: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, columnDefinition = "NUMERIC")
    open var price: BigDecimal = BigDecimal.ZERO,

    @Column(
        name = "realized_profit",
        nullable = false,
        columnDefinition = "NUMERIC"
    )
    open var realizedProfit: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false)
    open var timestamp: Instant = Instant.now()
)