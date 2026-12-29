package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.GridPoint
import com.aurox.gotham.domain.model.Sign
import kotlin.math.hypot

object Blocks {
    private const val SIDE_ORDER = "NSWE"
    private val OPPOSITE = mapOf("N" to "S", "S" to "N", "E" to "W", "W" to "E")

    /** Nearest first. The city often swaps from and to between a block's two sides, so their order is ignored. */
    fun group(signs: List<Sign>, here: GridPoint): List<Block> =
        signs.groupBy { it.street to setOf(it.fromStreet, it.toStreet) }.values
            .map { onBlock ->
                val listed = onBlock.groupBy { it.side }.map { (side, onSide) ->
                    BlockSide(side, onSide.mapNotNull { it.rule }.distinct(), onSide.map { it.position })
                }
                val missing = listed.mapNotNull { OPPOSITE[it.side] }.toSet() - listed.map { it.side }.toSet()
                val first = onBlock.first()
                Block(
                    first.street,
                    first.fromStreet,
                    first.toStreet,
                    (listed + missing.map { BlockSide(it, emptyList(), emptyList()) })
                        .sortedBy { SIDE_ORDER.indexOf(it.side) },
                    onBlock.minOf { hypot(it.position.x - here.x, it.position.y - here.y) }
                )
            }
            .sortedBy { it.distanceFeet }

    /** The nearest block on one of [streets], or the nearest of all when none match. */
    fun choose(blocks: List<Block>, streets: List<String>): Block? =
        blocks.firstOrNull { block -> streets.any { TicketQuery.sameStreet(it, block.street) } }
            ?: blocks.firstOrNull()

    /** The side a saved spot is on, or null if the city no longer lists rules there. */
    fun find(blocks: List<Block>, face: BlockFace): Pair<Block, BlockSide>? = blocks
        .filter { it.street == face.street && setOf(it.fromStreet, it.toStreet) == setOf(face.fromStreet, face.toStreet) }
        .firstNotNullOfOrNull { block ->
            block.sides.find { it.side == face.side && it.rules.isNotEmpty() }?.let { block to it }
        }

    fun face(block: Block, side: BlockSide) =
        BlockFace(block.street, block.fromStreet, block.toStreet, side.side, side.rules)
}
