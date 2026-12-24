package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "assets")
open class AssetEntity(

    @Id
    open var id: UUID = UUID.randomUUID(),

    @Column(nullable = false, length = 100)
    open var name: String = "",

    @Column(nullable = false, unique = true, length = 20)
    open var ticker: String = ""
)