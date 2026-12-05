package com.barberpro.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.barberpro.app.ui.theme.ChartColors
import com.barberpro.app.util.CurrencyFmt
import kotlin.math.cos
import kotlin.math.sin

/**
 * Gráfica de barras vertical con etiquetas.
 * @param data pares (etiqueta, valor)
 */
@Composable
fun BarChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 180.dp
) {
    if (data.isEmpty()) {
        Box(modifier.height(height), contentAlignment = Alignment.Center) {
            Text("Sin datos", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    val maxV = data.maxOf { it.second }.coerceAtLeast(0.0001)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = data.size
            val slot = size.width / n
            val barW = slot * 0.55f
            // línea base
            drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
            data.forEachIndexed { i, (_, v) ->
                val h = (v / maxV).toFloat() * (size.height - 8f)
                val left = i * slot + (slot - barW) / 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - h),
                    size = Size(barW, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 3f, barW / 3f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            data.forEach { (label, _) ->
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

/**
 * Gráfica de líneas con puntos para ingresos en el tiempo.
 */
@Composable
fun LineChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 180.dp
) {
    if (data.isEmpty()) {
        Box(modifier.height(height), contentAlignment = Alignment.Center) {
            Text("Sin datos", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    val maxV = data.maxOf { it.second }.coerceAtLeast(0.0001)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val fill = lineColor.copy(alpha = 0.15f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = data.size
            val stepX = if (n > 1) size.width / (n - 1) else size.width
            val pts = data.mapIndexed { i, (_, v) ->
                Offset(i * stepX, size.height - (v / maxV).toFloat() * (size.height - 12f) - 6f)
            }
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            val fillPath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
                lineTo(pts.last().x, size.height)
                lineTo(pts.first().x, size.height)
                close()
            }
            drawPath(fillPath, fill)
            drawPath(path, lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
            pts.forEach { p -> drawCircle(Color.White, radius = 7f, center = p); drawCircle(lineColor, radius = 4.5f, center = p) }
            drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            data.forEach { (label, _) ->
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

/**
 * Gráfica circular (donut) con leyenda.
 * @param data pares (etiqueta, valor)
 */
@Composable
fun DonutChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp
) {
    val total = data.sumOf { it.second }
    if (data.isEmpty() || total <= 0.0) {
        Box(modifier.height(height), contentAlignment = Alignment.Center) {
            Text("Sin datos", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    Row(modifier.heightIn(min = height), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(height * 0.9f)) {
            val stroke = Stroke(width = size.minDimension * 0.24f, cap = StrokeCap.Butt)
            var startAngle = -90f
            data.forEachIndexed { i, (_, v) ->
                val sweep = (v / total * 360.0).toFloat()
                drawArc(
                    color = ChartColors[i % ChartColors.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = stroke,
                    topLeft = Offset(stroke.width / 2f, stroke.width / 2f),
                    size = Size(size.width - stroke.width, size.height - stroke.width)
                )
                startAngle += sweep
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            data.forEachIndexed { i, (label, v) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(10.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(ChartColors[i % ChartColors.size])
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "$label · ${if (v == v.toDouble().toLong().toDouble()) v.toDouble().toLong().toString() else CurrencyFmt.format(v)}",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

/**
 * Barras horizontales comparativas (rendimiento por barbero).
 */
@Composable
fun HorizontalBarChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    if (data.isEmpty()) {
        Text("Sin datos", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        return
    }
    val maxV = data.maxOf { it.second }.coerceAtLeast(0.0001)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        data.forEachIndexed { i, (label, v) ->
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, maxLines = 1)
                    Text(CurrencyFmt.format(v), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(height * 0.4f)) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(Modifier.fillMaxSize()) {
                        drawRoundRect(
                            color = trackColor,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
                        )
                        val w = (v / maxV).toFloat() * size.width
                        drawRoundRect(
                            color = ChartColors[i % ChartColors.size],
                            size = Size(w.coerceAtLeast(size.height), size.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }
            }
        }
    }
}
