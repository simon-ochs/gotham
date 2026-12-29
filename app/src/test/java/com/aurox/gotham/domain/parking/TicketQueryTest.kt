package com.aurox.gotham.domain.parking

import org.junit.Assert.assertTrue
import org.junit.Test

class TicketQueryTest {
    @Test
    fun `covers the ways tickets spell an address`() {
        val variants = TicketQuery.streetVariants("1 AVENUE")
        assertTrue(variants.containsAll(listOf("1ST AVE", "1 AVE", "FIRST AVENUE")))
        assertTrue("100" in TicketQuery.nearbyHouseNumbers("110"))
        assertTrue("34-08" in TicketQuery.nearbyHouseNumbers("34-10"))
    }
}
