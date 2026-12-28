package com.example.batteryguard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.batteryguard.ui.theme.BatteryGuardTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BatteryGuardTheme {
                BatteryGuardScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryGuardScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var snapshot by remember { mutableStateOf(BatteryMonitor.read(context)) }
    var hasPermission by remember { mutableStateOf(UsageStatsHelper.hasUsagePermission(context)) }
    var topApps by remember {
        mutableStateOf(
            if (hasPermission) UsageStatsHelper.getTopAppsLast24Hours(context) else emptyList()
        )
    }

    // Listen to live battery updates
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                snapshot = BatteryMonitor.fromIntent(intent)
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { context.unregisterReceiver(receiver) }
    }

    // Refresh app usage stats when returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = UsageStatsHelper.hasUsagePermission(context)
                topApps = if (hasPermission) {
                    UsageStatsHelper.getTopAppsLast24Hours(context)
                } else {
                    emptyList()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "BatteryGuard",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BatterySummaryCard(snapshot)
            }

            item {
                QuickActionsCard(
                    onOpenBatterySaver = {
                        openSettings(context, Settings.ACTION_BATTERY_SAVER_SETTINGS)
                    },
                    onOpenDisplaySettings = {
                        openSettings(context, Settings.ACTION_DISPLAY_SETTINGS)
                    },
                    onOpenAppList = {
                        openSettings(context, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
                    }
                )
            }

            item {
                Text(
                    text = "Most active apps (last 24h)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (!hasPermission) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Grant Usage Access to spot heavy apps",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Android requires Usage Access before an app can show which apps spent the most foreground time.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    openSettings(context, Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                }
                            ) {
                                Text("Open Usage Access")
                            }
                        }
                    }
                }
            } else if (topApps.isEmpty()) {
                item {
                    Text(
                        text = "No usage data recorded yet. Try checking again after using your phone for a bit.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(topApps, key = { it.packageName }) { app ->
                    AppUsageRow(
                        app = app,
                        onOpenAppSettings = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", app.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    )
                }
            }

            item {
                TipsCard(snapshot)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BatterySummaryCard(snapshot: BatterySnapshot) {
    val icon = when {
        snapshot.isCharging -> Icons.Default.BatteryChargingFull
        snapshot.levelPercent <= 20 -> Icons.Default.BatteryAlert
        else -> Icons.Default.BatteryStd
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Battery icon",
                    tint = if (snapshot.levelPercent <= 20 && !snapshot.isCharging) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${snapshot.levelPercent}%",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${snapshot.statusText} • ${snapshot.powerSource}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { (snapshot.levelPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = if (snapshot.levelPercent <= 20 && !snapshot.isCharging) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricItem("Temp", String.format(Locale.US, "%.1f°C", snapshot.temperatureC))
                MetricItem("Voltage", String.format(Locale.US, "%.2f V", snapshot.voltageV))
                MetricItem("Health", snapshot.healthText)
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun QuickActionsCard(
    onOpenBatterySaver: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenAppList: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Quick Power Controls",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedButton(
                onClick = onOpenBatterySaver,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PowerSettingsNew, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Turn on Battery Saver")
            }
            OutlinedButton(
                onClick = onOpenDisplaySettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.BrightnessMedium, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lower Brightness / Timeout")
            }
            OutlinedButton(
                onClick = onOpenAppList,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Restrict Background Apps")
            }
        }
    }
}

@Composable
private fun AppUsageRow(
    app: AppUsageItem,
    onOpenAppSettings: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatDuration(app.foregroundMinutes),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedButton(onClick = onOpenAppSettings) {
                Text("Manage")
            }
        }
    }
}

@Composable
private fun TipsCard(snapshot: BatterySnapshot) {
    val tips = buildList {
        if (snapshot.temperatureC >= 40f) {
            add("Your battery is warm (${String.format(Locale.US, "%.1f°C", snapshot.temperatureC)}). Let it cool down and avoid heavy charging.")
        }
        add("Set background battery usage to "Restricted" for apps you rarely need notifications from.")
        add("Switch to Dark Mode and shorten screen timeout to 30 seconds.")
        add("Turn off Always-On Display, 5G, or Bluetooth when you don't need them.")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Drain-reduction tips",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            tips.forEach { tip ->
                Text(text = "• $tip", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun formatDuration(minutes: Long): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours > 0 -> "${hours}h ${mins}m foreground"
        else -> "${mins}m foreground"
    }
}

private fun openSettings(context: Context, action: String) {
    val intent = Intent(action)
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    } else {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
