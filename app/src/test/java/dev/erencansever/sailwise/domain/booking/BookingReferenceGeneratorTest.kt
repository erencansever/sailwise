package dev.erencansever.sailwise.domain.booking

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingReferenceGeneratorTest {

    @Test
    fun `references have the SLW prefix and six unambiguous characters`() {
        val generator = BookingReferenceGenerator(Random(42))

        repeat(1_000) {
            val reference = generator.next()
            assertTrue(reference, reference.matches(Regex("SLW-[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{6}")))
        }
    }

    @Test
    fun `same seed gives the same sequence`() {
        assertEquals(BookingReferenceGenerator(Random(7)).next(), BookingReferenceGenerator(Random(7)).next())
    }
}
