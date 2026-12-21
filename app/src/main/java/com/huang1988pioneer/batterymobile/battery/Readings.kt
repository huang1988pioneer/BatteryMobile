package com.huang1988pioneer.batterymobile.battery

import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.transformLatest

internal fun percentage(level: Int, scale: Int): Int? = when {
    scale <= 0 || level !in 0..scale -> null
    level == 0 -> 0
    level == scale -> 100
    else -> (level * 100.0 / scale).roundToInt().coerceIn(1, 99)
}

internal fun temperature(raw: Int): Float? = raw.takeUnless { it == Int.MIN_VALUE }?.div(10f)
internal fun voltage(raw: Int): Float? = raw.takeIf { it > 0 }?.div(1000f)

// Room v1 requires a non-null maximum. Any real reading replaces this value.
internal const val UNKNOWN_MAX = -Float.MAX_VALUE

internal val batterySharing = SharingStarted.WhileSubscribed(replayExpirationMillis = 0)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal fun <T, R> Flow<T>.refreshReadings(intervalMillis: Long = 2_000, read: (T) -> R) =
    transformLatest { event ->
        while (true) {
            emit(read(event))
            delay(intervalMillis)
        }
    }
