package com.v2ray.ang.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.SubscriptionUsageInfo
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.handler.SubscriptionInfoParser
import com.v2ray.ang.util.Utils

private const val MILLIS_PER_SECOND = 1000L
private const val MILLIS_PER_DAY = 86_400_000L
private const val EXPIRY_DATE_PATTERN = "yyyy-MM-dd"
private const val NO_EXPIRY_SYMBOL = "\u221E"
private const val CARD_ALPHA = 0.97f
private const val WARN_DAYS = 3L
private val WarnAmber = Color(0xFFE59A00)

/** Locale-neutral values the subscription information box renders. */
internal data class SubscriptionInfoUiModel(
    val title: String?,
    val usedBytes: Long,
    /** Traffic quota in bytes; 0 means unlimited. */
    val totalBytes: Long,
    /** Used share of the quota in 0..1; null when the quota is unlimited. */
    val trafficFraction: Float?,
    /** Expiry in epoch milliseconds; null when the subscription never expires. */
    val expireMillis: Long?,
    val expired: Boolean,
    val supportUrl: String?,
    val webPageUrl: String?,
) {
    val trafficLow: Boolean get() = trafficFraction != null && trafficFraction >= TRAFFIC_WARNING_FRACTION

    companion object {
        const val TRAFFIC_WARNING_FRACTION = 0.9f
    }
}

internal fun buildSubscriptionInfoUiModel(
    info: SubscriptionUsageInfo,
    nowMillis: Long,
): SubscriptionInfoUiModel {
    val unlimited = info.total <= 0L
    val expireMillis = info.expire.takeIf { it > 0L }?.let { it * MILLIS_PER_SECOND }
    return SubscriptionInfoUiModel(
        title = info.title,
        usedBytes = info.used,
        totalBytes = if (unlimited) 0L else info.total,
        trafficFraction = if (unlimited) null else (info.used.toDouble() / info.total).toFloat().coerceIn(0f, 1f),
        expireMillis = expireMillis,
        expired = expireMillis != null && expireMillis <= nowMillis,
        supportUrl = info.supportUrl,
        webPageUrl = info.webPageUrl,
    )
}

/** MatixNET: what the card warns the user about, most urgent first. */
private enum class SubscriptionWarning { EXPIRED, TRAFFIC_OVER, LAST_DAY, DAYS_LEFT, TRAFFIC_LOW }

/** The warning that fits [model] now, with the whole days left for [SubscriptionWarning.DAYS_LEFT]; null when none. */
private fun subscriptionWarning(model: SubscriptionInfoUiModel, nowMillis: Long): Pair<SubscriptionWarning, Long>? {
    // Rounded up: with two and a half days left the user has three days.
    val daysLeft = model.expireMillis?.let { (it - nowMillis + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY }
    val fraction = model.trafficFraction
    return when {
        model.expired -> SubscriptionWarning.EXPIRED to 0L
        fraction != null && fraction >= 1f -> SubscriptionWarning.TRAFFIC_OVER to 0L
        daysLeft != null && daysLeft <= 1L -> SubscriptionWarning.LAST_DAY to daysLeft
        daysLeft != null && daysLeft <= WARN_DAYS -> SubscriptionWarning.DAYS_LEFT to daysLeft
        model.trafficLow -> SubscriptionWarning.TRAFFIC_LOW to 0L
        else -> null
    }
}

/**
 * Fixed box on top of a subscription group showing the account information published by the
 * subscription panel: traffic, expiry date and shortcuts (support link, panel page, test, apps chart, update).
 * MatixNET: it warns when the traffic or the days are running out; [onTest], when given, adds a lightning icon that
 * tests the servers of the group, and [onUsage] an icon that opens the chart of the most used apps.
 */
@Composable
internal fun SubscriptionInfoCard(
    info: SubscriptionUsageInfo,
    fallbackTitle: String,
    onOpenLink: (String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    onTest: (() -> Unit)? = null,
    onUsage: (() -> Unit)? = null,
    actionButton: @Composable (Int, String, Boolean, () -> Unit) -> Unit = { icon, label, _, click ->
        CardIconButton(icon, label, click)
    },
) {
    val now = remember(info) { System.currentTimeMillis() }
    val model = remember(info) { buildSubscriptionInfoUiModel(info, now) }
    val warning = remember(model) { subscriptionWarning(model, now) }
    val warningColor = when (warning?.first) {
        null -> null
        SubscriptionWarning.EXPIRED, SubscriptionWarning.TRAFFIC_OVER -> MaterialTheme.colorScheme.error
        else -> WarnAmber
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
        // Almost opaque: the list scrolls underneath without showing through readably.
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = CARD_ALPHA),
        border = BorderStroke(
            if (warningColor != null) 1.dp else 0.5.dp,
            warningColor ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = model.title ?: fallbackTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                model.supportUrl?.let { url ->
                    actionButton(
                        if (SubscriptionInfoParser.isTelegramLink(url)) {
                            R.drawable.ic_telegram_24dp
                        } else {
                            R.drawable.ic_feedback_24dp
                        },
                        stringResource(R.string.sub_info_open_support),
                        false,
                    ) { onOpenLink(url) }
                }
                model.webPageUrl?.let { url ->
                    actionButton(R.drawable.ic_about_24dp, stringResource(R.string.sub_info_open_page), false) { onOpenLink(url) }
                }
                // MatixNET: the apps chart icon and the test icon, beside the update one.
                if (onUsage != null) {
                    actionButton(R.drawable.ic_per_apps_24dp, stringResource(R.string.mx2_usage_icon), false, onUsage)
                }
                if (onTest != null) {
                    actionButton(R.drawable.ic_flash_on_24dp, stringResource(R.string.title_real_ping_all_server), false, onTest)
                }
                actionButton(R.drawable.ic_refresh_24dp, stringResource(R.string.title_sub_update), true, onRefresh)
            }

            // MatixNET: the warning, when the traffic or the days are running out.
            if (warning != null && warningColor != null) {
                val message = when (warning.first) {
                    SubscriptionWarning.EXPIRED -> stringResource(R.string.mx2_warn_expired)
                    SubscriptionWarning.TRAFFIC_OVER -> stringResource(R.string.mx2_warn_traffic_over)
                    SubscriptionWarning.LAST_DAY -> stringResource(R.string.mx2_warn_last_day)
                    SubscriptionWarning.DAYS_LEFT -> stringResource(R.string.mx2_warn_days, warning.second.toInt())
                    SubscriptionWarning.TRAFFIC_LOW -> stringResource(R.string.mx2_warn_traffic)
                }
                Text(
                    text = message,
                    color = warningColor,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(end = 8.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(warningColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // One semantics node for the read-only figures so TalkBack reads them in one go.
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .semantics(mergeDescendants = true) {}
            ) {
                StatsRow(model)
                model.trafficFraction?.let { fraction ->
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .clearAndSetSemantics {},
                        color = if (model.trafficLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CardIconButton(iconRes: Int, contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
        Icon(
            painterResource(iconRes),
            contentDescription,
            Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun StatsRow(model: SubscriptionInfoUiModel) {
    val totalText = if (model.totalBytes > 0L) {
        model.totalBytes.toTrafficString()
    } else {
        stringResource(R.string.sub_info_unlimited)
    }
    // Figures and the slash between them always read left to right, also in right-to-left languages;
    // otherwise the bidi algorithm swaps "used / total" around the slash.
    val figuresStyle = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = stringResource(R.string.sub_info_traffic, model.usedBytes.toTrafficString(), totalText),
            modifier = Modifier.weight(1f, fill = false),
            style = figuresStyle,
            color = if (model.trafficLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.size(8.dp))
        Text(
            // No expiry date means the subscription never expires.
            text = model.expireMillis?.let { Utils.formatTimestamp(it, EXPIRY_DATE_PATTERN) } ?: NO_EXPIRY_SYMBOL,
            style = figuresStyle,
            color = if (model.expired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
