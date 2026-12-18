package com.tjsmoapp.watchfacemaker.ui

import android.content.Context
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.tjsmoapp.watchfacemaker.model.ClockFont
import com.tjsmoapp.watchfacemaker.model.ClockType
import com.tjsmoapp.watchfacemaker.model.FaceDesign
import java.time.LocalTime
import kotlinx.coroutines.delay

/**
 * Live preview of a [FaceDesign] on a round 450 x 450 face, matching the Galaxy Watch5 screen.
 * Draws the same elements, positions and colors that [com.tjsmoapp.watchfacemaker.wff.WffWriter] writes.
 */
@Composable
fun FacePreview(design: FaceDesign, background: ImageBitmap?, modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(1000)
        }
    }

    val context = LocalContext.current
    val typefaces = remember { ClockFont.entries.associateWith { loadTypeface(context, it) } }
    val complicationTypeface = typefaces.getValue(ClockFont.DEVICE)

    Canvas(modifier.aspectRatio(1f).clip(CircleShape)) {
        val scale = size.width / FaceDesign.SIZE
        drawRect(Color(design.backgroundColor))
        if (background != null) {
            drawImage(
                background,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            )
        }
        design.complications.filter { it.enabled }.forEach { slot ->
            val col = Color(slot.color ?: design.complicationColor)
            val center = Offset(slot.centerX * scale, slot.centerY * scale)
            drawCircle(col, radius = 48 * scale, center = center, style = Stroke(2 * scale))
            drawLabel(sampleValue(slot.source.name), center, 24 * scale, col, complicationTypeface)
        }
        if (design.clockType != ClockType.ANALOG) {
            val both = design.clockType == ClockType.BOTH
            val text = "%d:%02d".format(if (now.hour % 12 == 0) 12 else now.hour % 12, now.minute)
            val y = if (both) 313f else 225f
            drawLabel(text, Offset(size.width / 2, y * scale), (if (both) 44 else 96) * scale, Color(design.clockColor), typefaces.getValue(design.clockFont))
        }
        if (design.clockType != ClockType.DIGITAL) {
            val col = Color(design.clockColor)
            val h = (now.hour % 12 + now.minute / 60f) * 30f
            val m = (now.minute + now.second / 60f) * 6f
            val s = now.second * 6f
            hand(h, 100 * scale, 12 * scale, col)
            hand(m, 160 * scale, 8 * scale, col)
            hand(s, 180 * scale, 3 * scale, col)
        }
    }
}

private fun DrawScope.hand(angle: Float, length: Float, width: Float, color: Color) {
    rotate(angle) {
        drawLine(color, center, Offset(center.x, center.y - length), width, StrokeCap.Round)
    }
}

/** Loads the same font file that goes into the face APK, so the preview matches the watch. */
fun loadTypeface(context: Context, font: ClockFont): Typeface =
    font.assetFile?.let { Typeface.createFromAsset(context.assets, "fonts/$it") } ?: Typeface.DEFAULT

private fun DrawScope.drawLabel(text: String, at: Offset, sizePx: Float, color: Color, face: Typeface) {
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        textSize = sizePx
        textAlign = android.graphics.Paint.Align.CENTER
        this.color = color.toArgb()
        typeface = face
    }
    val baseline = at.y - (paint.descent() + paint.ascent()) / 2
    drawContext.canvas.nativeCanvas.drawText(text, at.x, baseline, paint)
}

private fun sampleValue(source: String): String = when (source) {
    "STEPS" -> "6,240"
    "BATTERY" -> "82%"
    "HEART_RATE" -> "72"
    "DATE" -> "FRI 18"
    "NEXT_EVENT" -> "10:30"
    else -> "7:42"
}
