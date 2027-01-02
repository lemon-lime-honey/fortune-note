package com.fortunenote.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fortunenote.app.ui.theme.AstroTheme

@Composable
fun AstroSquareChartBox(
    contentPadding: Dp,
    modifier: Modifier = Modifier,
    onDraw: DrawScope.() -> Unit
) {
    val colors = AstroTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(colors.background, RoundedCornerShape(8.dp))
            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(), onDraw = onDraw)
    }
}

fun createAstroMonoPaint(
    argb: Int,
    textSizePx: Float,
    style: Int = Typeface.BOLD
): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = argb
    textSize = textSizePx
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.MONOSPACE, style)
}

fun DrawScope.drawCenteredNativeText(
    text: String,
    x: Float,
    y: Float,
    paint: Paint
) {
    val fm = paint.fontMetrics
    val baselineOffset = -(fm.ascent + fm.descent) / 2f
    drawContext.canvas.nativeCanvas.drawText(text, x, y + baselineOffset, paint)
}

fun DrawScope.drawCenteredNativeText(
    text: String,
    pos: Offset,
    paint: Paint
) {
    drawCenteredNativeText(text, pos.x, pos.y, paint)
}
