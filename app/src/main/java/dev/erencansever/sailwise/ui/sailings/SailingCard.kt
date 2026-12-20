package dev.erencansever.sailwise.ui.sailings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.erencansever.sailwise.R
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.ui.format.Formatters
import dev.erencansever.sailwise.ui.format.currentLocale
import dev.erencansever.sailwise.ui.format.formatDuration
import dev.erencansever.sailwise.ui.theme.SailwiseTheme
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun SailingCard(
    sailing: Sailing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = currentLocale(),
) {
    val route = sailing.route
    val status = sailing.status
    val isCancelled = status is SailingStatus.Cancelled

    ElevatedCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}, // read by TalkBack as one item
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .alpha(if (isCancelled) 0.6f else 1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.route_title, route.origin.city, route.destination.city),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                StatusBadge(status)
            }

            // Both time blocks share the width equally and the duration never wraps, so the layout holds
            // on narrow (320 dp) screens: long port names ellipsize instead of squeezing the middle.
            Row(verticalAlignment = Alignment.CenterVertically) {
                TimeBlock(
                    expected = Formatters.time(sailing.expectedDeparture, locale),
                    scheduled = Formatters.time(sailing.scheduledDeparture, locale).takeIf { status is SailingStatus.Delayed },
                    caption = route.origin.name,
                    isCancelled = isCancelled,
                    modifier = Modifier.weight(1f),
                )
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = formatDuration(route.duration),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    HorizontalDivider(Modifier.width(40.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
                val daysLater = ChronoUnit.DAYS.between(
                    sailing.expectedDeparture.toLocalDate(),
                    sailing.expectedArrival.toLocalDate(),
                )
                TimeBlock(
                    expected = Formatters.time(sailing.expectedArrival, locale) +
                        if (daysLater > 0) " " + stringResource(R.string.next_day_suffix, daysLater) else "",
                    scheduled = null,
                    caption = route.destination.name,
                    isCancelled = isCancelled,
                    alignEnd = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = route.vesselName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                route.priceFrom?.let { price ->
                    Text(
                        text = stringResource(R.string.price_from, Formatters.price(price, locale)),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            val reason = when (status) {
                is SailingStatus.Delayed -> status.reason
                is SailingStatus.Cancelled -> status.reason
                SailingStatus.OnTime -> null
            }
            reason?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCancelled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun TimeBlock(
    expected: String,
    scheduled: String?,
    caption: String,
    isCancelled: Boolean,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
) {
    Column(modifier, horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        if (scheduled != null) {
            Text(
                text = scheduled,
                style = MaterialTheme.typography.labelSmall,
                textDecoration = TextDecoration.LineThrough,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Shrinks (down to 16 sp) instead of clipping when "10:30 AM +1" does not fit a narrow card.
        val timeColor = if (scheduled != null) MaterialTheme.colorScheme.tertiary else LocalContentColor.current
        BasicText(
            text = expected,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (isCancelled) TextDecoration.LineThrough else null,
            ),
            color = { timeColor },
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 24.sp, stepSize = 1.sp),
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StatusBadge(status: SailingStatus, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (label, container, content) = when (status) {
        SailingStatus.OnTime ->
            Triple(stringResource(R.string.status_on_time), colors.secondaryContainer, colors.onSecondaryContainer)
        is SailingStatus.Delayed ->
            Triple(
                stringResource(R.string.status_delayed, status.delay.toMinutes()),
                colors.tertiaryContainer,
                colors.onTertiaryContainer,
            )
        is SailingStatus.Cancelled ->
            Triple(stringResource(R.string.status_cancelled), colors.errorContainer, colors.onErrorContainer)
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = container, contentColor = content) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SailingCardPreview() {
    SailwiseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SailingsPreviewData.sailings.forEach { SailingCard(it, onClick = {}, locale = Locale.UK) }
        }
    }
}
