package com.aurox.gotham.domain.parking

/** Spellings of an address as they appear in the parking violations datasets. */
object TicketQuery {
    private val SUFFIXES = listOf(
        setOf("AVENUE", "AVE", "AV"), setOf("STREET", "ST"), setOf("BOULEVARD", "BLVD"),
        setOf("PLACE", "PL"), setOf("ROAD", "RD"), setOf("DRIVE", "DR"), setOf("PARKWAY", "PKWY"),
        setOf("LANE", "LN"), setOf("COURT", "CT"), setOf("TERRACE", "TER")
    )
    private val DIRECTIONS = listOf(
        setOf("EAST", "E"), setOf("WEST", "W"), setOf("NORTH", "N"), setOf("SOUTH", "S")
    )
    private val ORDINAL_WORDS = listOf(
        "FIRST", "SECOND", "THIRD", "FOURTH", "FIFTH", "SIXTH",
        "SEVENTH", "EIGHTH", "NINTH", "TENTH", "ELEVENTH", "TWELFTH"
    )
    private const val HOUSE_SPAN = 12

    fun streetVariants(street: String): List<String> {
        val tokens = street.uppercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val options = tokens.mapIndexed { index, token ->
            val bare = token.replace(Regex("(?<=\\d)(ST|ND|RD|TH)$"), "")
            val number = bare.toIntOrNull() ?: (ORDINAL_WORDS.indexOf(bare) + 1).takeIf { it > 0 }
            when {
                number != null -> listOfNotNull("$number", ordinal(number), ORDINAL_WORDS.getOrNull(number - 1))
                index == tokens.lastIndex && index > 0 ->
                    SUFFIXES.firstOrNull { token in it }?.toList() ?: listOf(token)
                index == 0 && tokens.size > 2 ->
                    DIRECTIONS.firstOrNull { token in it }?.toList() ?: listOf(token)
                else -> listOf(token)
            }
        }
        return options.fold(listOf("")) { prefixes, next ->
            prefixes.flatMap { prefix -> next.map { "$prefix $it".trim() } }
        }
    }

    fun sameStreet(a: String, b: String): Boolean =
        streetVariants(a).intersect(streetVariants(b).toSet()).isNotEmpty()

    /** House numbers on the same side of the street, close enough to share the block. */
    fun nearbyHouseNumbers(houseNumber: String): List<String> {
        val prefix = houseNumber.substringBeforeLast('-', "")
        val tail = houseNumber.substringAfterLast('-')
        val number = tail.toIntOrNull() ?: return listOf(houseNumber)
        return (number - HOUSE_SPAN..number + HOUSE_SPAN step 2).filter { it > 0 }.map {
            if (prefix.isEmpty()) "$it" else "$prefix-${it.toString().padStart(tail.length, '0')}"
        }
    }

    private fun ordinal(n: Int): String = "$n" + when {
        n % 100 in 11..13 -> "TH"
        n % 10 == 1 -> "ST"
        n % 10 == 2 -> "ND"
        n % 10 == 3 -> "RD"
        else -> "TH"
    }
}
