package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity

import jakarta.persistence.*
import java.math.BigDecimal
import java.util.UUID

@Entity
@Table(
    name = "positions",
    uniqueConstraints = [
        UniqueConstraint(
            columnNames = ["portfolio_id", "asset_id"]
        )
    ]
)
open class PositionEntity(

    @Id
    open var id: UUID = UUID.randomUUID(),

    @Column(name = "portfolio_id", nullable = false)
    open var portfolioId: UUID = UUID.randomUUID(),

    @Column(name = "asset_id", nullable = false)
    open var assetId: UUID = UUID.randomUUID(),

    @Column(nullable = false, columnDefinition = "NUMERIC")
    open var quantity: BigDecimal = BigDecimal.ZERO,

    @Column(
        name = "average_price",
        nullable = false,
        columnDefinition = "NUMERIC"
    )
    open var averagePrice: BigDecimal = BigDecimal.ZERO,

    @Column(
        name = "acquisition_cost",
        nullable = false,
        columnDefinition = "NUMERIC"
    )
    open var acquisitionCost: BigDecimal = BigDecimal.ZERO,

    @Column(
        name = "realized_profit",
        nullable = false,
        columnDefinition = "NUMERIC"
    )
    open var realizedProfit: BigDecimal = BigDecimal.ZERO
)