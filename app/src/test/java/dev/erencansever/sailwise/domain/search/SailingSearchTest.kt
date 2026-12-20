package dev.erencansever.sailwise.domain.search

import dev.erencansever.sailwise.domain.model.Port
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import dev.erencansever.sailwise.testing.TestData
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class SailingSearchTest {

    private val date = LocalDate.of(2026, 12, 20)
    private val cesme = TestData.route(id = "ces-chi").copy(
        origin = Port("TRCES", "Çeşme Port", "Çeşme", "TR", ZoneId.of("Europe/Istanbul")),
        destination = Port("GRJKH", "Chios Port", "Chios", "GR", ZoneId.of("Europe/Athens")),
        vesselName = "MV Aegean Breeze",
    )
    private val kiel = TestData.route(id = "kie-kla").copy(
        origin = Port("DEKEL", "Kiel Ferry Terminal", "Kiel", "DE", ZoneId.of("Europe/Berlin")),
        destination = Port("LTKLJ", "Klaipėda Ferry Terminal", "Klaipėda", "LT", ZoneId.of("Europe/Vilnius")),
    )
    private val bursa = TestData.route(id = "ist-bur") // Istanbul -> Bursa (Güzelyalı)
    private val sailings = SailingScheduler.sailingsOn(date, listOf(cesme, kiel, bursa), emptyList())

    private fun ids(query: String, hideCancelled: Boolean = false) =
        SailingSearch.filter(sailings, query, hideCancelled).map { it.route.id }

    @Test
    fun `blank query returns everything`() {
        assertEquals(3, ids("  ").size)
    }

    @Test
    fun `matching ignores case and diacritics`() {
        assertEquals(listOf("ces-chi"), ids("CESME"))
        assertEquals(listOf("kie-kla"), ids("klaipeda"))
        assertEquals(listOf("ist-bur"), ids("guzelyali"))
        assertEquals(listOf("ist-bur"), ids("İSTANBUL"))
    }

    @Test
    fun `every word must match`() {
        assertEquals(listOf("ces-chi"), ids("chios aegean"))
        assertEquals(emptyList<String>(), ids("chios kiel"))
    }

    @Test
    fun `port codes and vessel names are searchable`() {
        assertEquals(listOf("kie-kla"), ids("dekel"))
        assertEquals(listOf("ces-chi"), ids("breeze"))
    }

    @Test
    fun `hide cancelled removes cancelled sailings only`() {
        val withCancelled = sailings.map { if (it.route.id == "kie-kla") it.copy(status = SailingStatus.Cancelled(null)) else it }

        val result = SailingSearch.filter(withCancelled, "", hideCancelled = true).map { it.route.id }

        assertEquals(listOf("ces-chi", "ist-bur").sorted(), result.sorted())
    }
}
