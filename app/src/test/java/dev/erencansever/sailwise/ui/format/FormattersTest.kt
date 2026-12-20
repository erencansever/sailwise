package dev.erencansever.sailwise.ui.format

import dev.erencansever.sailwise.domain.model.Money
import java.util.Currency
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `whole amounts drop the decimals`() {
        assertEquals("£49", Formatters.price(Money(4900, Currency.getInstance("GBP")), Locale.UK))
    }

    @Test
    fun `fractional amounts keep the decimals`() {
        assertEquals("£49.50", Formatters.price(Money(4950, Currency.getInstance("GBP")), Locale.UK))
    }

    @Test
    fun `minor units follow the currency`() {
        // JPY has no minor unit: 1500 means ¥1,500, not ¥15.00
        assertEquals("¥1,500", Formatters.price(Money(1500, Currency.getInstance("JPY")), Locale.JAPAN).replace('￥', '¥'))
    }
}
