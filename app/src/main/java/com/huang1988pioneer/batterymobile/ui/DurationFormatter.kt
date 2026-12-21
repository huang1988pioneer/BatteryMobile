package com.huang1988pioneer.batterymobile.ui

internal fun formatDuration(milliseconds: Long): String {
    if (milliseconds in 1L until 60_000L) return "不到 1 分鐘"
    val totalMinutes = (milliseconds / 60_000).coerceAtLeast(0)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours} 小時 ${minutes} 分" else "${minutes} 分鐘"
}

internal fun chargeEstimate(milliseconds: Long?): String? = when {
    milliseconds == null || milliseconds <= 0 -> null
    milliseconds < 60_000 -> "預計 1 分鐘內充滿"
    else -> "約 ${formatDuration(milliseconds)}充滿"
}
