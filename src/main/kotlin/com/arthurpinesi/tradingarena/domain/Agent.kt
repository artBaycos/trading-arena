package com.arthurpinesi.tradingarena.domain

import java.util.UUID

data class Agent(
    val name: String,
    val id: UUID = UUID.randomUUID()
)