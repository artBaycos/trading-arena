package com.arthurpinesi.tradingarena.com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity

import jakarta.persistence.*
import java.math.BigDecimal
import java.util.UUID

@Entity
@Table(name = "portfolios")
open class PortfolioEntity(

    @Id
    open var id: UUID = UUID.randomUUID(),

    @Column(name = "agent_id", nullable = false, unique = true)
    open var agentId: UUID = UUID.randomUUID(),

    @Column(nullable = false, columnDefinition = "NUMERIC")
    open var balance: BigDecimal = BigDecimal.ZERO
)

