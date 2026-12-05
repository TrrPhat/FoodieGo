package com.app.foodiego.domain

import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

sealed interface OpenStatus {
    data class OpenNow(val closesAt: String?, val closingSoon: Boolean) : OpenStatus
    data class ClosedNow(val opensAt: String?) : OpenStatus
    data object Open24Hours : OpenStatus
    data object Unknown : OpenStatus
}

private data class TimeWindow(val startMin: Int, val endMin: Int, val startText: String, val endText: String) {
    fun contains(nowMin: Int): Int? = when {
        startMin == 0 && endMin == 1440 -> 1440
        endMin > startMin -> if (nowMin in startMin until endMin) endMin - nowMin else null
        else -> when {
            nowMin >= startMin -> (1440 - nowMin) + endMin
            nowMin < endMin -> endMin - nowMin
            else -> null
        }
    }
}

private val rangeRegex = Regex("""(\d{1,2})\s*[:hH]\s*(\d{2})?\s*[-–—~]\s*(\d{1,2})\s*[:hH]?\s*(\d{2})?""")

private fun formatMinutes(totalMin: Int): String {
    val norm = ((totalMin % 1440) + 1440) % 1440
    return String.format(Locale.US, "%02d:%02d", norm / 60, norm % 60)
}

fun evaluateOpeningHours(
    raw: String?,
    now: LocalTime = LocalTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))
): OpenStatus {
    val text = raw?.trim().orEmpty()
    if (text.isBlank()) return OpenStatus.Unknown

    val lower = normalized(text)
    if ("24/7" in lower || "24h" in lower || "ca ngay" in lower || "mo cua 24" in lower) {
        return OpenStatus.Open24Hours
    }

    val windows = rangeRegex.findAll(text).mapNotNull { m ->
        val sh = m.groupValues[1].toIntOrNull() ?: return@mapNotNull null
        val sm = m.groupValues[2].toIntOrNull() ?: 0
        val eh = m.groupValues[3].toIntOrNull() ?: return@mapNotNull null
        val em = m.groupValues[4].toIntOrNull() ?: 0
        if (sh !in 0..23 || sm !in 0..59 || eh !in 0..24 || em !in 0..59) return@mapNotNull null
        val startMin = sh * 60 + sm
        val endMin = eh * 60 + em
        if (eh == 24 && em != 0) return@mapNotNull null
        if (startMin == endMin) {
            TimeWindow(0, 1440, "00:00", "24:00")
        } else {
            TimeWindow(startMin, endMin, formatMinutes(startMin), if (endMin == 1440) "24:00" else formatMinutes(endMin))
        }
    }.toList()

    if (windows.isEmpty()) return OpenStatus.Unknown
    if (windows.any { it.startMin == 0 && it.endMin == 1440 }) return OpenStatus.Open24Hours

    val nowMin = now.hour * 60 + now.minute
    for (window in windows) {
        val remaining = window.contains(nowMin)
        if (remaining != null) {
            return OpenStatus.OpenNow(closesAt = window.endText, closingSoon = remaining in 1..45)
        }
    }

    val upcoming = windows.minByOrNull { window ->
        val diff = window.startMin - nowMin
        if (diff > 0) diff else diff + 1440
    }
    return OpenStatus.ClosedNow(opensAt = upcoming?.startText)
}

fun openStatusLabel(status: OpenStatus): String = when (status) {
    is OpenStatus.Open24Hours -> "Mở cửa 24/7"
    is OpenStatus.OpenNow -> if (status.closingSoon && status.closesAt != null) "Sắp đóng · ${status.closesAt}" else "Đang mở cửa"
    is OpenStatus.ClosedNow -> if (status.opensAt != null) "Đã đóng · Mở ${status.opensAt}" else "Đang đóng cửa"
    is OpenStatus.Unknown -> "Chưa rõ giờ"
}
