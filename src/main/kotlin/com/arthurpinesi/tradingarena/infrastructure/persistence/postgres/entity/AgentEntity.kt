package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "agents")
open class AgentEntity(

    @Id
    open var id: UUID = UUID.randomUUID(),

    @Column(nullable = false, unique = true, length = 100)
    open var name: String = ""
)