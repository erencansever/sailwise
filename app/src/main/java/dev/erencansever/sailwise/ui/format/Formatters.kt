package dev.erencansever.sailwise.ui.format

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import dev.erencansever.sailwise.R
import dev.erencansever.sailwise.domain.model.Money
import dev.erencansever.sailwise.domain.result.DataError
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Locale-aware formatting. Times are shown in the port's local time, as printed on tickets. */
object Formatters {

    fun time(dateTime: ZonedDateTime, locale: Locale): String =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(dateTime)

    /** Whole amounts drop the decimals ("₺450", not "₺450.00"). */
    fun price(money: Money, locale: Locale): String {
        val amount = BigDecimal.valueOf(money.amountMinor, money.currency.defaultFractionDigits)
        return NumberFormat.getCurrencyInstance(locale).apply {
            currency = money.currency
            if (amount.stripTrailingZeros().scale() <= 0) {
                minimumFractionDigits = 0
                maximumFractionDigits = 0
            }
        }.format(amount)
    }

    fun shortDate(date: LocalDate, locale: Locale): String =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale).format(date)

    fun longDate(date: LocalDate, locale: Locale): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(date)

    /** Localized UTC offset of that moment, e.g. "GMT+3" (handles daylight saving time). */
    fun utcOffset(dateTime: ZonedDateTime, locale: Locale): String =
        DateTimeFormatter.ofPattern("O", locale).format(dateTime)
}

/**
 * The current UI locale, read through the composition so the UI recomposes
 * when the user changes their language (Locale.getDefault() would not).
 */
@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
fun formatDuration(duration: Duration): String {
    val hours = duration.toHours()
    val minutes = duration.toMinutes() % 60 // toMinutesPart() needs API 31; minSdk is 26
    return when {
        hours == 0L -> stringResource(R.string.duration_minutes, minutes)
        minutes == 0L -> stringResource(R.string.duration_hours, hours)
        else -> stringResource(R.string.duration_hours_minutes, hours, minutes)
    }
}

@Composable
fun dateLabel(date: LocalDate, today: LocalDate, locale: Locale): String = when (date) {
    today -> stringResource(R.string.date_today)
    today.plusDays(1) -> stringResource(R.string.date_tomorrow)
    else -> Formatters.shortDate(date, locale)
}

@Composable
fun errorMessage(error: DataError): String = when (error) {
    DataError.Network -> stringResource(R.string.error_network)
    is DataError.Server -> stringResource(R.string.error_server, error.code)
    DataError.Parsing -> stringResource(R.string.error_parsing)
}
