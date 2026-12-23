package com.arthurpinesi.tradingarena.domain

import kotlin.test.assertEquals
import kotlin.test.Test
import kotlin.test.assertFailsWith

class AssetTest {

    @Test
    fun `should reject empty name`() {
        assertFailsWith<IllegalArgumentException> {
            Asset(name = "", ticker = "PETR4")
        }
    }

    @Test
    fun `should reject empty ticker`() {
        assertFailsWith<IllegalArgumentException> {
            Asset(name = "Petrobras", ticker = "")
        }
    }
    @Test
    fun `should create a valid asset`() {
        val asset = Asset(
            name = "Petrobras",
            ticker = "PETR4"
        )

        assertEquals("Petrobras", asset.name)
        assertEquals("PETR4", asset.ticker)
    }
}