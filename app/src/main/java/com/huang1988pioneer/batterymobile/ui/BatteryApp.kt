package com.huang1988pioneer.batterymobile.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huang1988pioneer.batterymobile.battery.BatterySnapshot
import com.huang1988pioneer.batterymobile.data.ChargingSessionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun BatteryApp(viewModel: BatteryViewModel) {
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val cycleCount by viewModel.cycleCount.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                modifier = Modifier.navigationBarsPadding(),
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                listOf("總覽" to Icons.Rounded.Home, "歷史" to Icons.Rounded.History).forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(item.second, contentDescription = item.first) },
                        label = { Text(item.first) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                    )
                }
            }
        },
    ) { padding ->
        AnimatedContent(targetState = tab, label = "tab") { selected ->
            if (selected == 0) HomeScreen(battery, sessions, cycleCount, Modifier.padding(padding))
            else HistoryScreen(sessions, viewModel::clearHistory, Modifier.padding(padding))
        }
    }
}

@Composable
private fun HomeScreen(battery: BatterySnapshot, sessions: List<ChargingSessionEntity>, cycleCount: Int, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Bolt, null, tint = MaterialTheme.colorScheme.primary)
                }
                Column {
                    Text("BATTERY MOBILE", fontSize = 12.sp, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.primary)
                    Text("電池狀態", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { BatteryHero(battery) }
        item { LastChargeCard(sessions.firstOrNull { it.endTime != null }) }
        item { Text("即時數據", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        item { MetricsGrid(battery, cycleCount) }
        item {
            Text(
                "裝置提供的電流與預估時間可能因廠牌而異。充電歷史會從安裝本 App 後開始記錄。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BatteryHero(battery: BatterySnapshot) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(28.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(modifier = Modifier.size(142.dp), contentAlignment = Alignment.Center) {
                val primary = MaterialTheme.colorScheme.primary
                val track = MaterialTheme.colorScheme.surfaceVariant
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(track, -90f, 360f, false, style = Stroke(13.dp.toPx(), cap = StrokeCap.Round))
                    drawArc(primary, -90f, 360f * battery.level / 100f, false, style = Stroke(13.dp.toPx(), cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${battery.level}%", fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    Text(battery.statusLabel, color = MaterialTheme.colorScheme.primary)
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(if (battery.isCharging) "正在充電" else "電池供電")
                Text(
                    battery.currentMilliamp?.let { "%+,d mA".format(it) } ?: "電流不支援",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    battery.chargeTimeRemainingMillis?.let { "約 ${formatDuration(it)} 充滿" } ?: battery.chargerType,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatusPill(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = CircleShape) {
        Text(text, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
    }
}

@Composable
private fun LastChargeCard(session: ChargingSessionEntity?) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.size(10.dp))
                Text("上次充電", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (session == null) {
                Text("尚無紀錄", style = MaterialTheme.typography.headlineSmall)
                Text("下次連接充電器後會自動建立充電紀錄", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text(formatDateTime(session.endTime!!), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text("${session.startLevel}%  →  ${session.endLevel ?: session.startLevel}%", color = MaterialTheme.colorScheme.primary)
                    }
                    Text(formatDuration(session.endTime!! - session.startTime), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MetricsGrid(battery: BatterySnapshot, cycleCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("溫度", "%.1f °C".format(battery.temperatureCelsius), Icons.Rounded.Thermostat, Modifier.weight(1f))
            MetricCard("電壓", "%.2f V".format(battery.voltageVolt), Icons.Rounded.Bolt, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("健康狀態", battery.healthLabel, Icons.Rounded.Battery5Bar, Modifier.weight(1f))
            MetricCard("電池技術", battery.technology, Icons.Rounded.Battery5Bar, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("循環次數", "$cycleCount 次", Icons.Rounded.History, Modifier.weight(1f))
            MetricCard("充電方式", battery.chargerType, Icons.Rounded.Bolt, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, icon: ImageVector, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HistoryScreen(sessions: List<ChargingSessionEntity>, onClear: () -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("充電歷史", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("共 ${sessions.size} 次紀錄", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (sessions.isNotEmpty()) IconButton(onClear) { Icon(Icons.Rounded.DeleteOutline, "清除歷史") }
            }
        }
        if (sessions.isEmpty()) {
            item { EmptyHistory() }
        } else {
            item { SessionChart(sessions.filter { it.endTime != null }.take(7).reversed()) }
            items(sessions, key = { it.id }) { session -> SessionRow(session) }
        }
    }
}

@Composable
private fun SessionChart(sessions: List<ChargingSessionEntity>) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(18.dp)) {
            Text("最近充入電量", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            val barColor = MaterialTheme.colorScheme.primary
            Canvas(Modifier.fillMaxWidth().height(100.dp)) {
                if (sessions.isNotEmpty()) {
                    val slot = size.width / sessions.size
                    sessions.forEachIndexed { index, session ->
                        val gained = max(1, (session.endLevel ?: session.startLevel) - session.startLevel)
                        val barHeight = size.height * gained / 100f
                        drawRoundRect(
                            barColor,
                            topLeft = Offset(index * slot + slot * .18f, size.height - barHeight),
                            size = Size(slot * .64f, barHeight),
                            cornerRadius = CornerRadius(10f, 10f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(session: ChargingSessionEntity) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDateTime(session.startTime), fontWeight = FontWeight.Bold)
                Text(
                    session.endTime?.let { formatDuration(it - session.startTime) } ?: "充電中",
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .35f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${session.startLevel}% → ${session.endLevel?.let { "$it%" } ?: "—"}")
                Text(session.chargerType, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("最高 %.1f°C".format(session.maxTemperatureCelsius), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EmptyHistory() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.History, null, modifier = Modifier.size(52.dp), tint = MaterialTheme.colorScheme.primary)
        Text("還沒有充電紀錄", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("連接充電器後，Battery Mobile 會自動記錄", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun formatDuration(milliseconds: Long): String {
    val totalMinutes = (milliseconds / 60_000).coerceAtLeast(0)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours} 小時 ${minutes} 分" else "${minutes} 分鐘"
}

private fun formatDateTime(timestamp: Long): String =
    SimpleDateFormat("M月d日 HH:mm", Locale.TAIWAN).format(Date(timestamp))
