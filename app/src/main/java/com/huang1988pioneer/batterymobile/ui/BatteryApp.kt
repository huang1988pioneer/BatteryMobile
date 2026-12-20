package com.huang1988pioneer.batterymobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huang1988pioneer.batterymobile.battery.UNKNOWN_MAX
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huang1988pioneer.batterymobile.R
import com.huang1988pioneer.batterymobile.battery.BatterySnapshot
import com.huang1988pioneer.batterymobile.data.ChargingSessionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val panelShape = RoundedCornerShape(20.dp)
private val readoutFont = FontFamily.Monospace

@Composable
fun BatteryApp(viewModel: BatteryViewModel) {
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    var history by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
                    listOf("總覽" to Icons.Rounded.Dashboard, "歷史" to Icons.Rounded.History).forEachIndexed { index, (name, icon) ->
                        NavigationBarItem(
                            selected = history == (index == 1),
                            onClick = { history = index == 1 },
                            icon = { Icon(icon, null) },
                            label = { Text(name) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        },
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            val page = Modifier.widthIn(max = 640.dp).fillMaxSize()
            if (history) HistoryScreen(sessions, viewModel::clearHistory, page)
            else HomeScreen(battery, sessions.firstOrNull { it.endTime != null }, { history = true }, page)
        }
    }
}

@Composable
private fun PageTitle(title: String, action: @Composable () -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(
                painterResource(R.drawable.ic_cell), null,
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary),
                tint = Color.Unspecified,
            )
            Text("BATTERY MOBILE", fontFamily = readoutFont, fontWeight = FontWeight.Bold,
                fontSize = 12.sp, letterSpacing = 1.6.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold)
            action()
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun HomeScreen(battery: BatterySnapshot, last: ChargingSessionEntity?, openHistory: () -> Unit, modifier: Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { PageTitle("電池總覽") }
        item { BatteryHero(battery) }
        item { SectionTitle("即時讀數") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Reading("溫度", battery.temperatureCelsius?.let { "%.1f °C".format(it) } ?: "—", Icons.Rounded.Thermostat,
                    MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                Reading("電壓", battery.voltageVolt?.let { "%.2f V".format(it) } ?: "—", Icons.Rounded.Bolt,
                    MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            }
        }
        item {
            Surface(shape = panelShape, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Detail("即時電流", battery.currentMilliamp?.let { "%+,d mA".format(it) } ?: "不支援")
                    Detail("健康狀態", battery.healthLabel)
                    Detail("電池技術", battery.technology)
                    Detail("循環次數", battery.cycleCount?.let { "$it 次" } ?: "不支援", last = true)
                }
            }
        }
        item {
            Surface(shape = panelShape, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.clickable(onClickLabel = "查看充電歷史", onClick = openHistory).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("上次充電", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
                    }
                    val end = last?.endTime
                    Text(if (last != null && end != null) "${formatDateTime(end)}  ·  ${formatDuration(end - last.startTime)}"
                        else "首次充電完成後會顯示紀錄", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (last != null) Text(levelRange(last), fontFamily = readoutFont)
                }
            }
        }
    }
}

@Composable
private fun BatteryHero(battery: BatterySnapshot) {
    val colors = MaterialTheme.colorScheme
    val level = battery.level ?: 0
    val loading = battery.level == null
    Surface(color = colors.primary, contentColor = colors.onPrimary, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("目前電量", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text(battery.statusLabel, Modifier.background(colors.onPrimary, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
                    color = colors.primary, style = MaterialTheme.typography.labelMedium)
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(if (loading) "—" else level.toString(), fontSize = 72.sp, lineHeight = 80.sp,
                    fontWeight = FontWeight.Black, letterSpacing = (-3).sp)
                if (!loading) Text("%", Modifier.padding(start = 4.dp, bottom = 10.dp), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
            val ink = colors.onPrimary
            Canvas(Modifier.fillMaxWidth().height(27.dp)) {
                val step = size.width / 24.5f
                repeat(24) { i ->
                    val x = step * i
                    fun segment(fraction: Float) = Path().apply {
                        moveTo(x + step * .5f, 0f)
                        lineTo(x + step * (.5f + .83f * fraction), 0f)
                        lineTo(x + step * .83f * fraction, size.height)
                        lineTo(x, size.height)
                        close()
                    }
                    drawPath(segment(1f), ink.copy(alpha = .18f))
                    val fraction = (level * 24 / 100f - i).coerceIn(0f, 1f)
                    if (!loading && fraction > 0f) drawPath(segment(fraction), ink)
                }
            }
            Spacer(Modifier.height(14.dp))
            val remaining = battery.chargeTimeRemainingMillis?.takeIf { !loading && battery.isCharging && level < 100 }
            Text(listOfNotNull(if (battery.chargerType == "未連接") "電源未連接" else battery.chargerType,
                remaining?.let { "約 ${formatDuration(it)}充滿" }).joinToString("  ·  "),
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Reading(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Surface(modifier, shape = panelShape, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, null, Modifier.size(18.dp), tint = color)
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontFamily = readoutFont, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Detail(label: String, value: String, last: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
    if (!last) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun HistoryScreen(sessions: List<ChargingSessionEntity>, onClear: () -> Unit, modifier: Modifier) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    LazyColumn(modifier, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            PageTitle("充電歷史") {
                if (sessions.isNotEmpty()) IconButton(onClick = { confirmClear = true }) {
                    Icon(Icons.Rounded.DeleteOutline, "清除歷史", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (sessions.isEmpty()) {
            item {
                Surface(shape = panelShape, color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.History, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("尚無充電紀錄", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("連接充電器後會自動開始記錄。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            val recent = sessions.filter { it.endTime != null && it.endLevel != null }.take(7).reversed()
            if (recent.isNotEmpty()) item { SessionChart(recent) }
            item { SectionTitle("充電紀錄 · ${sessions.size} 次") }
            items(sessions, key = { it.id }) { session ->
                Surface(shape = panelShape, color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(formatDateTime(session.startTime), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(levelRange(session), fontFamily = readoutFont, style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        val duration = session.endTime?.let { formatDuration(it - session.startTime) } ?: "充電中"
                        val peak = session.maxTemperatureCelsius.takeUnless { it == UNKNOWN_MAX }
                            ?.let { "%.1f °C".format(it) } ?: "—"
                        Text("$duration  ·  ${session.chargerType}  ·  最高 $peak",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("清除充電歷史？") },
        text = { Text("所有本機充電紀錄都會刪除。") },
        confirmButton = { TextButton(onClick = { confirmClear = false; onClear() }) { Text("清除", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("取消") } })
}

@Composable
private fun SessionChart(sessions: List<ChargingSessionEntity>) {
    Surface(shape = panelShape, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionTitle("最近 ${sessions.size} 次充入電量")
            val gains = sessions.map { ((it.endLevel ?: it.startLevel) - it.startLevel).coerceIn(0, 100) }
            val colors = MaterialTheme.colorScheme
            val largeText = LocalDensity.current.fontScale > 1.3f
            if (largeText) {
                sessions.zip(gains).forEach { (session, gain) -> Detail(formatDateTime(session.startTime), "$gain%") }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    gains.forEachIndexed { index, gain ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$gain%", style = MaterialTheme.typography.labelSmall)
                            Box(Modifier.padding(vertical = 5.dp).height(62.dp).width(12.dp)
                                .background(colors.surfaceVariant, CircleShape), contentAlignment = Alignment.BottomCenter) {
                                Box(Modifier.fillMaxWidth().fillMaxHeight(gain / 100f).background(colors.primary, CircleShape))
                            }
                            Text(SimpleDateFormat("M/d", Locale.TAIWAN).format(Date(sessions[index].startTime)),
                                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun levelRange(session: ChargingSessionEntity) =
    "${session.startLevel}% → ${session.endLevel?.let { "$it%" } ?: if (session.endTime == null) "…" else "—"}"

internal fun formatDuration(milliseconds: Long): String {
    val totalMinutes = (milliseconds / 60_000).coerceAtLeast(0)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours} 小時 ${minutes} 分" else "${minutes} 分鐘"
}

private fun formatDateTime(timestamp: Long): String =
    SimpleDateFormat("M月d日 HH:mm", Locale.TAIWAN).format(Date(timestamp))
