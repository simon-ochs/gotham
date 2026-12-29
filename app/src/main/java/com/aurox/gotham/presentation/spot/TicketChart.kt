package com.aurox.gotham.presentation.spot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.parking.TicketWindows
import com.aurox.gotham.presentation.theme.ChartMedium
import com.aurox.gotham.presentation.theme.ChartOutside
import com.aurox.gotham.presentation.theme.ChartStrong
import com.aurox.gotham.presentation.theme.ChartWeak

private const val MAX_BARS = 30

/** Every ticket in the posted window. When [detailed], bars can be tapped and shaded by risk level: the strongest bars stay inside the ticket window even at the highest risk. */
@Composable
fun TicketChart(history: DayHistory, risk: RiskLevel, detailed: Boolean) {
    if (TicketWindows.find(history, risk) == null) return
    val length = history.rule.minutes
    val barMinutes = (length + MAX_BARS - 1) / MAX_BARS
    val bars = remember(history) {
        IntArray((length + barMinutes - 1) / barMinutes).also { bars ->
            history.days.flatten().forEach { bars[it / barMinutes]++ }
        }
    }
    val levels = if (detailed) RiskLevel.entries.filter { it.percent >= risk.percent }.sortedByDescending { it.percent }
    else listOf(risk)
    val colors = remember(history, risk, detailed) {
        val windows = levels.map { it to TicketWindows.minutes(history, it) }
        bars.indices.map { bar ->
            val start = bar * barMinutes
            windows.firstOrNull { (_, window) ->
                window != null && start <= window.last && start + barMinutes > window.first
            }?.let { (level, _) -> if (detailed) level.color else ChartStrong } ?: ChartOutside
        }
    }
    var picked by remember(history) { mutableStateOf<Int?>(null) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val axis = MaterialTheme.colorScheme.outlineVariant
    val highlight = MaterialTheme.colorScheme.surfaceVariant
    val labels = MaterialTheme.typography.labelSmall

    fun describe(bar: Int): String {
        val start = history.rule.start.plusMinutes(bar * barMinutes.toLong())
        val time = if (barMinutes == 1) SpotFormat.time(start)
        else SpotFormat.hours(start, start.plusMinutes(minOf(barMinutes, length - bar * barMinutes).toLong()))
        return "$time: ${bars[bar]} ${if (bars[bar] == 1) "ticket" else "tickets"}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (detailed) {
            Text(
                picked?.let(::describe) ?: "Tap a bar for its count.",
                style = labels,
                color = if (picked == null) muted else MaterialTheme.colorScheme.onSurface
            )
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .semantics {
                    contentDescription = bars.indices.filter { bars[it] > 0 }.joinToString(", ", transform = ::describe)
                }
                .pointerInput(history, detailed) {
                    if (!detailed) return@pointerInput
                    detectTapGestures { tap ->
                        val bar = (tap.x * bars.size / size.width).toInt().coerceIn(bars.indices)
                        picked = if (picked == bar) null else bar
                    }
                }
        ) {
            val slot = size.width / bars.size
            val width = minOf(slot - 2.dp.toPx(), 24.dp.toPx())
            val radius = CornerRadius(minOf(4.dp.toPx(), width / 2))
            val tallest = bars.max().coerceAtLeast(1)
            picked?.let { drawRect(highlight, Offset(it * slot, 0f), Size(slot, size.height)) }
            bars.forEachIndexed { index, count ->
                if (count == 0) return@forEachIndexed
                val left = index * slot + (slot - width) / 2
                val top = size.height * (1 - count.toFloat() / tallest)
                val bar = Path().apply {
                    addRoundRect(
                        RoundRect(Rect(left, top, left + width, size.height), topLeft = radius, topRight = radius)
                    )
                }
                drawPath(bar, colors[index])
            }
            drawLine(axis, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            listOf(0, length / 2, length).forEach {
                Text(SpotFormat.time(history.rule.start.plusMinutes(it.toLong())), style = labels, color = muted)
            }
        }
        if (detailed) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Window at", style = labels, color = muted)
                levels.forEach { Key(it.color, "${it.percent}%") }
                Key(ChartOutside, "Outside")
            }
        }
    }
}

private val RiskLevel.color: Color
    get() = when (this) {
        RiskLevel.FIVE -> ChartWeak
        RiskLevel.TEN -> ChartMedium
        RiskLevel.TWENTY -> ChartStrong
    }

@Composable
private fun Key(color: Color, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, RoundedCornerShape(2.dp)))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
