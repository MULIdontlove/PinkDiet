package com.pinkshi.localdiet.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pinkshi.localdiet.ui.theme.CreamDark
import com.pinkshi.localdiet.ui.theme.Ink
import com.pinkshi.localdiet.ui.theme.RoseLight
import com.pinkshi.localdiet.ui.theme.Yellow
import kotlin.math.min

@Composable
fun StickerCard(
    modifier: Modifier = Modifier,
    tapeColor: Color = Yellow,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = modifier) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
        Tape(
            color = tapeColor,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .rotate(-3f)
        )
    }
}

@Composable
fun Tape(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 82.dp, height = 25.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    listOf(color.copy(alpha = 0.72f), color.copy(alpha = 0.92f))
                )
            )
    )
}

@Composable
fun DashedLine(
    modifier: Modifier = Modifier,
    color: Color = RoseLight,
    strokeWidth: Float = 2f
) {
    Canvas(modifier = modifier.fillMaxWidth().height(8.dp)) {
        var x = 0f
        val dash = 10.dp.toPx()
        val gap = 7.dp.toPx()
        while (x < size.width) {
            drawLine(
                color = color,
                start = Offset(x, size.height / 2),
                end = Offset(minOf(x + dash, size.width), size.height / 2),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            x += dash + gap
        }
    }
}

@Composable
fun CalorieRing(
    consumed: Double,
    target: Double,
    modifier: Modifier = Modifier
) {
    val progress = if (target <= 0) 0f else (consumed / target).toFloat().coerceIn(0f, 1f)
    Box(modifier = modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
            val stroke = 16.dp.toPx()
            val diameter = min(size.width, size.height) - stroke
            val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
            drawArc(
                color = CreamDark,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = androidx.compose.ui.geometry.Size(diameter, diameter),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = RoseLight,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = androidx.compose.ui.geometry.Size(diameter, diameter),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${consumed.toInt()}", style = MaterialTheme.typography.headlineSmall, color = Ink)
            Text("/ ${target.toInt()} kcal", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun LittleFlower(modifier: Modifier = Modifier, color: Color = RoseLight) {
    Canvas(modifier = modifier.size(42.dp)) {
        val radius = size.minDimension * 0.19f
        repeat(5) { index ->
            val angle = Math.toRadians((index * 72.0) - 90.0)
            drawCircle(
                color = color,
                radius = radius,
                center = Offset(
                    size.width / 2 + (kotlin.math.cos(angle) * radius * 1.25).toFloat(),
                    size.height / 2 + (kotlin.math.sin(angle) * radius * 1.25).toFloat()
                )
            )
        }
        drawCircle(color = Yellow, radius = radius * 0.8f)
    }
}
