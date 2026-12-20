package dev.erencansever.sailwise.domain.search

import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.SailingStatus
import java.text.Normalizer
import java.util.Locale

/**
 * Client-side search and filtering of sailings.
 *
 * Matching is accent- and case-insensitive so that "cesme" finds "Çeşme", "klaipeda" finds
 * "Klaipėda" and "istanbul" finds "İstanbul" — users rarely type diacritics on the go.
 * Every word of the query must match somewhere (port, city, port code or vessel).
 */
object SailingSearch {

    private val combiningMarks = Regex("\\p{Mn}+")

    fun filter(sailings: List<Sailing>, query: String, hideCancelled: Boolean): List<Sailing> {
        val terms = normalize(query).split(' ').filter { it.isNotBlank() }
        return sailings.filter { sailing ->
            (!hideCancelled || sailing.status !is SailingStatus.Cancelled) &&
                terms.all { term -> sailing.searchableText().contains(term) }
        }
    }

    private fun Sailing.searchableText(): String = normalize(
        listOf(
            route.origin.city, route.origin.name, route.origin.code,
            route.destination.city, route.destination.name, route.destination.code,
            route.vesselName,
        ).joinToString(" "),
    )

    internal fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(Locale.ROOT).replace('ı', 'i'), Normalizer.Form.NFD)
            .replace(combiningMarks, "")
            .trim()
}
