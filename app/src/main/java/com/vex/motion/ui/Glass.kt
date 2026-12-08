package com.vex.motion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.vex.motion.R
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Kartu kaca gelap: gradasi hitam, tepi merah tipis, pendar merah di sudut. */
fun Modifier.glass(radius: Dp = 24.dp, glow: Boolean = true): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(Color(0xF01B1416), Color(0xF50A0708))))
        .then(
            if (glow) Modifier.drawBehind {
                if (size.width > 1f) {
                    drawRect(
                        Brush.radialGradient(
                            listOf(Color(0x40FF1E36), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 1.05f), radius = size.width * 0.7f
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            listOf(Color(0x22FF1E36), Color.Transparent),
                            center = Offset(size.width * 0.95f, size.height * -0.05f), radius = size.width * 0.5f
                        )
                    )
                }
            } else Modifier
        )
        .border(1.dp, Brush.linearGradient(listOf(Color(0x88FF2A40), Color(0x18FFFFFF), Color(0x66FF1E36))), shape)
}

/** Latar hitam dengan pendar dan goresan cahaya merah diagonal. */
@Composable
fun VexBackground(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0507), C.Bg, Color(0xFF080304))))
        if (w > 1f) {
            drawCircle(
                Brush.radialGradient(listOf(Color(0x55FF1E36), Color.Transparent), Offset(w * 0.1f, h * 0.02f), w * 0.8f),
                w * 0.8f, Offset(w * 0.1f, h * 0.02f)
            )
            drawCircle(
                Brush.radialGradient(listOf(Color(0x40D0102A), Color.Transparent), Offset(w * 0.95f, h * 0.98f), w * 0.9f),
                w * 0.9f, Offset(w * 0.95f, h * 0.98f)
            )
        }
        fun streak(x1: Float, y1: Float, x2: Float, y2: Float, wd: Float, a: Float) =
            drawLine(Color(0xFFFF1E36).copy(alpha = a), Offset(w * x1, h * y1), Offset(w * x2, h * y2), wd, StrokeCap.Round)
        streak(-0.10f, 0.22f, 0.85f, -0.04f, 3f, 0.10f)
        streak(-0.05f, 0.30f, 1.10f, 0.00f, 1.5f, 0.14f)
        streak(0.20f, 1.05f, 1.10f, 0.62f, 4f, 0.09f)
        streak(0.00f, 0.96f, 1.05f, 0.70f, 1.5f, 0.12f)
        streak(0.45f, 1.05f, 1.15f, 0.84f, 2.5f, 0.10f)
    }
}

/** Logo VexMotion (huruf V dengan busur merah). Tinggi diatur, lebar mengikuti rasio gambar. */
@Composable
fun VexLogo(logoSize: Dp = 40.dp, modifier: Modifier = Modifier) {
    Image(
        painterResource(R.drawable.vex_logo), "VexMotion",
        modifier.height(logoSize).aspectRatio(LOGO_RATIO), contentScale = ContentScale.Fit
    )
}

private const val LOGO_RATIO = 1.5459f

/** Logo + tulisan "VexMotion" miring. */
@Composable
fun VexWordmark(fontSize: Int = 24, logoSize: Dp = 46.dp, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        VexLogo(logoSize)
        Spacer(Modifier.width(10.dp))
        Text("VexMotion", color = Color.White, fontSize = fontSize.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium)
    }
}
