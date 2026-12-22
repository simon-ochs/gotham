package com.aurox.gotham.data.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddressFormatterTest {

    @Test
    fun `expands spelled-out direction and suffix`() {
        assertEquals("E 81 St", AddressFormatter.normalizeStreet("EAST 81 STREET"))
    }

    @Test
    fun `keeps already normalized street`() {
        assertEquals("E 82nd St", AddressFormatter.normalizeStreet("E 82nd St"))
    }

    @Test
    fun `lowercases ordinals and title-cases names`() {
        assertEquals("W 38th St", AddressFormatter.normalizeStreet("W 38TH ST"))
        assertEquals("St Nicholas Ave", AddressFormatter.normalizeStreet("ST NICHOLAS AVE"))
        assertEquals("Keap St", AddressFormatter.normalizeStreet("KEAP STREET"))
    }

    @Test
    fun `does not treat a lone direction as a prefix`() {
        assertEquals("East", AddressFormatter.normalizeStreet("EAST"))
    }

    @Test
    fun `blank street normalizes to empty`() {
        assertEquals("", AddressFormatter.normalizeStreet("  "))
    }

    @Test
    fun `maps county variants to boroughs`() {
        assertEquals("Manhattan", AddressFormatter.boroughFor("NY"))
        assertEquals("Manhattan", AddressFormatter.boroughFor("MN"))
        assertEquals("Bronx", AddressFormatter.boroughFor("Bronx"))
        assertEquals("Brooklyn", AddressFormatter.boroughFor("K"))
        assertEquals("Brooklyn", AddressFormatter.boroughFor("Kings"))
        assertEquals("Queens", AddressFormatter.boroughFor("q"))
        assertEquals("Queens", AddressFormatter.boroughFor("QNS"))
        assertEquals("Staten Island", AddressFormatter.boroughFor("ST"))
        assertEquals("Staten Island", AddressFormatter.boroughFor("Rich"))
    }

    @Test
    fun `unknown or missing county has no borough`() {
        assertNull(AddressFormatter.boroughFor("106"))
        assertNull(AddressFormatter.boroughFor(null))
    }
}
