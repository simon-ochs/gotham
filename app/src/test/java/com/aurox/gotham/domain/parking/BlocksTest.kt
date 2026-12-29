package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.GridPoint
import com.aurox.gotham.domain.model.Sign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

class BlocksTest {
    private val rule = AlternateSideRule(setOf(DayOfWeek.MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
    private fun sign(street: String, from: String, to: String, side: String, x: Double, rule: AlternateSideRule? = this.rule) =
        Sign(street, from, to, side, rule, GridPoint(x, 0.0))

    @Test
    fun `pairs sides whose cross streets are swapped`() {
        val block = Blocks.group(
            listOf(
                sign("1 AVENUE", "EAST 10 STREET", "EAST 11 STREET", "E", 10.0),
                sign("1 AVENUE", "EAST 11 STREET", "EAST 10 STREET", "W", 20.0)
            ),
            GridPoint(0.0, 0.0)
        ).single()
        assertEquals(listOf("W", "E"), block.sides.map { it.side })
        assertTrue(block.sides.all { it.rules == listOf(rule) })
    }

    @Test
    fun `shows the opposite side as unlisted`() {
        val block = Blocks.group(listOf(sign("A", "B", "C", "N", 0.0)), GridPoint(0.0, 0.0)).single()
        assertEquals(listOf("N", "S"), block.sides.map { it.side })
        assertTrue(block.sides.last().rules.isEmpty())
    }

    @Test
    fun `a nearer block without alternate side signs is not mistaken for its neighbor`() {
        val blocks = Blocks.group(
            listOf(sign("1 AVENUE", "A", "B", "E", 90.0), sign("1 AVENUE", "B", "C", "E", 10.0, rule = null)),
            GridPoint(0.0, 0.0)
        )
        val chosen = Blocks.choose(blocks, listOf("1 AVENUE"))!!
        assertEquals("C", chosen.toStreet)
        assertFalse(chosen.hasRules)
    }

    @Test
    fun `prefers a block on the same street over a nearer one`() {
        val blocks = Blocks.group(
            listOf(sign("EAST 11 STREET", "A", "B", "N", 10.0), sign("1 AVENUE", "C", "D", "E", 90.0)),
            GridPoint(0.0, 0.0)
        )
        assertEquals("1 AVENUE", Blocks.choose(blocks, listOf("FIRST AVENUE"))?.street)
        assertEquals("EAST 11 STREET", Blocks.choose(blocks, listOf("PARK AVENUE"))?.street)
    }
}
