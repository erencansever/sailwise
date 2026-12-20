package dev.erencansever.sailwise.domain.booking

import javax.inject.Inject
import kotlin.random.Random

/**
 * Booking references like `SLW-7K3Q9P`. The alphabet leaves out characters that are easy to
 * confuse when read aloud or typed (0/O, 1/I/L), as airlines and ferry operators do.
 */
class BookingReferenceGenerator @Inject constructor(private val random: Random) {

    fun next(): String = PREFIX + (1..LENGTH).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")

    companion object {
        const val PREFIX = "SLW-"
        const val LENGTH = 6
        const val ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    }
}
