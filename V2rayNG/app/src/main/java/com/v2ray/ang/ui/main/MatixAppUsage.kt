package com.v2ray.ang.ui.main

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** MatixNET: how much data an app used, for the chart of the most used apps. */
internal data class AppUsage(val label: String, val bytes: Long)

/** Whether the user allowed this app to read the usage of the others, the "usage access" of the system settings. */
internal fun hasUsageAccess(context: Context): Boolean {
    val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    return mode == AppOpsManager.MODE_ALLOWED
}

/** The [limit] apps that used the most data (Wi-Fi and mobile) in the last [days] days, the biggest first. */
@Suppress("DEPRECATION")
internal fun loadAppUsage(context: Context, days: Int = 30, limit: Int = 8): List<AppUsage> {
    val manager = context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
    val end = System.currentTimeMillis()
    val start = end - days * 86_400_000L
    val bytesByUid = HashMap<Int, Long>()
    for (type in intArrayOf(ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE)) {
        try {
            val summary = manager.querySummary(type, null, start, end)
            val bucket = NetworkStats.Bucket()
            while (summary.hasNextBucket()) {
                summary.getNextBucket(bucket)
                bytesByUid[bucket.uid] = (bytesByUid[bucket.uid] ?: 0L) + bucket.rxBytes + bucket.txBytes
            }
            summary.close()
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "MatixNET: the usage of the apps could not be read", e)
        }
    }
    val packageManager = context.packageManager
    val bytesByLabel = HashMap<String, Long>()
    for ((uid, bytes) in bytesByUid) {
        if (uid < 10000 || bytes <= 0L) continue // the system itself, not an app
        val label = try {
            val packageName = packageManager.getPackagesForUid(uid)?.firstOrNull() ?: continue
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
        } catch (e: Exception) {
            continue
        }
        bytesByLabel[label] = (bytesByLabel[label] ?: 0L) + bytes
    }
    return bytesByLabel.map { AppUsage(it.key, it.value) }.sortedByDescending { it.bytes }.take(limit)
}

/**
 * MatixNET: the chart of the most used apps. The system hands the usage of the other apps only to an app the user
 * allowed in the "usage access" settings; without that, the dialog says so and opens the page.
 */
@Composable
internal fun AppUsageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val allowed = remember { hasUsageAccess(context) }
    var items by remember { mutableStateOf<List<AppUsage>?>(null) }
    LaunchedEffect(allowed) {
        if (allowed) items = withContext(Dispatchers.IO) { loadAppUsage(context) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(stringResource(R.string.mx2_usage_title))
                Text(
                    stringResource(R.string.mx2_usage_sub),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            when {
                !allowed -> Text(stringResource(R.string.mx2_usage_need_permission))
                items == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(32.dp))
                }
                items.orEmpty().isEmpty() -> Text(stringResource(R.string.mx2_usage_empty))
                else -> {
                    val list = items.orEmpty()
                    val biggest = list.first().bytes.coerceAtLeast(1L)
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        list.forEach { app ->
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        app.label,
                                        Modifier.weight(1f),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        app.bytes.toTrafficString(),
                                        Modifier.padding(start = 8.dp),
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    Modifier
                                        .padding(top = 4.dp)
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth((app.bytes.toFloat() / biggest).coerceIn(0.02f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!allowed) {
                TextButton(onClick = {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        LogUtil.e(AppConfig.TAG, "MatixNET: the usage access settings could not be opened", e)
                    }
                    onDismiss()
                }) { Text(stringResource(R.string.mx2_usage_grant)) }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.mx2_close)) }
            }
        },
        dismissButton = {
            if (!allowed) TextButton(onClick = onDismiss) { Text(stringResource(R.string.mx2_close)) }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}
