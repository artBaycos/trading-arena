package com.arthurpinesi.tradingarena.domain

import java.util.*

data class Asset(
    val name: String,
    val ticker: String,
    val id: UUID = UUID.randomUUID()
){

    init {
        require(ticker.isNotBlank()) { "Identifier of a ticker must be named" }
        require(name.isNotBlank()) { "Name of a ticker must be named" }
    }
}

