package com.vex.motion.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vex.motion.effects.LibItem
import com.vex.motion.engine.StackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Tombol utama merah. */
@Composable
fun GradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: Ic? = null, enabled: Boolean = true, height: Dp = 48.dp) {
    Row(
        modifier.height(height).clip(RoundedCornerShape(height / 2))
            .background(if (enabled) BrandBrush else Brush.horizontalGradient(listOf(C.CardHi, C.CardHi)))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) { Icon24(icon, tint = Color.White, size = 18.dp); Spacer(Modifier.size(8.dp)) }
        Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Tombol sekunder berbingkai kaca. */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: Ic? = null, height: Dp = 48.dp) {
    Row(
        modifier.height(height).clip(RoundedCornerShape(height / 2)).border(1.dp, C.RedLine, RoundedCornerShape(height / 2))
            .background(Color(0x14FFFFFF)).clickable(onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) { Icon24(icon, tint = C.TextHi, size = 18.dp); Spacer(Modifier.size(8.dp)) }
        Text(text, color = C.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Tombol ikon bulat. */
@Composable
fun IconBtn(
    ic: Ic, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    tint: Color = C.TextHi, size: Dp = 40.dp, bg: Color = Color(0x16FFFFFF)
) {
    Box(
        modifier.size(size).clip(CircleShape).background(bg).alpha(if (enabled) 1f else 0.35f).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon24(ic, tint = tint, size = size * 0.5f) }
}

/** Tombol ikon yang aktif selama ditekan-tahan (dipakai untuk bandingkan dengan gambar asli). */
@Composable
fun HoldIconBtn(
    ic: Ic, onHold: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    size: Dp = 40.dp, tint: Color = C.TextHi, bg: Color = Color(0x16FFFFFF)
) {
    Box(
        modifier.size(size).clip(CircleShape).background(bg).alpha(if (enabled) 1f else 0.35f)
            .pointerInput(enabled) {
                if (enabled) detectTapGestures(onPress = { onHold(true); tryAwaitRelease(); onHold(false) })
            },
        contentAlignment = Alignment.Center
    ) { Icon24(ic, tint = tint, size = size * 0.5f) }
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(if (selected) C.Red else Color(0x14FFFFFF))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (selected) Color.White else C.TextLo, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

/** Tab teks dengan garis bawah merah saat aktif (gaya panel Effects). */
@Composable
fun UnderlineTab(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clickable(onClick = onClick).padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text, color = if (selected) Color.White else C.TextLo, fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
        )
        Box(Modifier.height(2.dp).width(if (selected) 28.dp else 0.dp).clip(RoundedCornerShape(50)).background(C.Red))
    }
}

/** Kartu item pustaka: gambar dengan nama di bagian bawah. Ketuk = tambah, tekan lama = favorit. */
@Composable
fun LibCard(item: LibItem, favorite: Boolean, onTap: () -> Unit, onLong: () -> Unit, modifier: Modifier = Modifier, inStack: Boolean = false) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.aspectRatio(1.05f).clip(shape).background(C.Surface)
            .border(if (inStack) 1.5.dp else 1.dp, if (inStack) C.Red else Color(0x1AFFFFFF), shape)
            .pointerInput(item.key) { detectTapGestures(onTap = { onTap() }, onLongPress = { onLong() }) }
    ) {
        if (item.thumb != 0) {
            val fit = item.kind == StackItem.Kind.STICKER
            Image(
                painterResource(item.thumb), item.name,
                Modifier.fillMaxSize().padding(if (fit) 14.dp else 0.dp),
                contentScale = if (fit) ContentScale.Fit else ContentScale.Crop
            )
        } else {   // preset impor: gambar dari file bila sudah dibuat, kalau belum kotak gradasi
            val path = item.thumbPath
            val bmp by produceState<ImageBitmap?>(null, path) {
                value = if (path == null) null else withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
            }
            val b = bmp
            if (b != null) Image(b, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Box(Modifier.fillMaxSize().background(BrandBrush), contentAlignment = Alignment.Center) { Icon24(Ic.Spark, tint = Color.White, size = 26.dp) }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000)))).padding(top = 14.dp, bottom = 5.dp, start = 4.dp, end = 4.dp)) {
            Text(item.name, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (favorite) Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) { Icon24(Ic.Star, tint = C.Gold, size = 15.dp) }
    }
}

/** Chip persegi bulat kecil (filter kategori). */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.clip(shape).background(if (selected) Color(0xFF8E1220) else Color(0xFF1A1416))
            .border(1.dp, if (selected) C.Red else Color(0x22FFFFFF), shape)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (selected) Color.White else C.TextLo, fontSize = 12.sp, maxLines = 1) }
}

/** Slider merah dengan label di kiri. */
@Composable
fun LabeledSlider(label: String, value: Float, onChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, valueText: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.TextLo, fontSize = 11.sp, modifier = Modifier.size(width = 58.dp, height = 20.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = C.Red, inactiveTrackColor = C.CardHi)
        )
        Text(valueText, color = C.TextHi, fontSize = 11.sp, textAlign = TextAlign.End, modifier = Modifier.size(width = 40.dp, height = 20.dp))
    }
}

@Composable
fun Banner(text: String, color: Color, onClose: (() -> Unit)?, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(color)
            .border(1.dp, C.RedLine, RoundedCornerShape(14.dp)).padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = Color.White, fontSize = 12.sp, maxLines = 4, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) Text(action, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onAction).padding(horizontal = 10.dp, vertical = 6.dp))
        if (onClose != null) Text("Tutup", color = Color(0xCCFFFFFF), fontSize = 12.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClose).padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

// ------------------------------------------------------------------ gambar proyek

/** Decode thumbnail dari Uri (hasil ekspor). Null bila file sudah dihapus dari Galeri. */
suspend fun decodeThumb(ctx: Context, uri: String, target: Int = 360): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val u = Uri.parse(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var s = 1
        while (bounds.outWidth / (s * 2) >= target && bounds.outHeight / (s * 2) >= target) s *= 2
        val o = BitmapFactory.Options().apply { inSampleSize = s }
        ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
    }.getOrNull()
}

/** Bintang empat sudut merah bercahaya, dipakai sebagai gambar kosong proyek. */
@Composable
fun SparkleThumb(modifier: Modifier = Modifier) {
    Canvas(modifier.background(Brush.verticalGradient(listOf(Color(0xFF140607), Color(0xFF050506))))) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.30f
        if (r > 1f) {
            drawCircle(Brush.radialGradient(listOf(Color(0x66FF1E36), Color.Transparent), c, r * 2f), r * 2f, c)
            val p = Path()
            p.moveTo(c.x, c.y - r); p.quadraticBezierTo(c.x, c.y, c.x + r, c.y)
            p.quadraticBezierTo(c.x, c.y, c.x, c.y + r); p.quadraticBezierTo(c.x, c.y, c.x - r, c.y)
            p.quadraticBezierTo(c.x, c.y, c.x, c.y - r); p.close()
            drawPath(p, C.Red)
        }
    }
}

/** Thumbnail proyek dari Uri; jika gagal dimuat tampil bintang merah. */
@Composable
fun UriThumb(uri: String, modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, uri) { value = decodeThumb(ctx, uri)?.asImageBitmap() }
    val b = bmp
    if (b != null) Image(b, null, modifier, contentScale = ContentScale.Crop) else SparkleThumb(modifier)
}
