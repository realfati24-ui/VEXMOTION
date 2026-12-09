package com.vex.motion.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vex.motion.data.UserPresets
import com.vex.motion.effects.EffectCatalog
import com.vex.motion.effects.FxCategory
import com.vex.motion.effects.LibItem
import com.vex.motion.effects.Library
import com.vex.motion.engine.StackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt

// ================================================================== Effects Library

private class FxChip(val title: String, val pick: (Library) -> List<LibItem>)

private fun basicFx(lib: Library) = lib.all.filter { it.kind == StackItem.Kind.EFFECT }
private fun basicIn(lib: Library, cat: FxCategory): List<LibItem> {
    val ids = EffectCatalog.effects.filter { it.category == cat }.map { it.id }.toSet()
    return basicFx(lib).filter { it.id in ids }
}

private val FX_CHIPS = listOf(
    FxChip("All") { basicFx(it) },
    FxChip("Glow") { basicIn(it, FxCategory.CAHAYA) },
    FxChip("Blur") { basicIn(it, FxCategory.BLUR) },
    FxChip("Glitch") { basicIn(it, FxCategory.GLITCH) },
    FxChip("Distort") { basicIn(it, FxCategory.DISTORSI) },
    FxChip("Color") { basicIn(it, FxCategory.WARNA) },
    FxChip("Stylize") { basicIn(it, FxCategory.STILISASI) },
    FxChip("Presets") { l -> l.all.filter { it.kind == StackItem.Kind.PRESET } },
    FxChip("LUT") { l -> l.all.filter { it.kind == StackItem.Kind.LUT } },
    FxChip("Overlay") { l -> l.all.filter { it.kind == StackItem.Kind.OVERLAY } },
    FxChip("Stickers") { l -> l.all.filter { it.kind == StackItem.Kind.STICKER } },
    FxChip("Frames") { l -> l.all.filter { it.kind == StackItem.Kind.FRAME } },
)
private const val CHIP_RECENT = 12
private const val CHIP_FAV = 13
private const val CHIP_SAVED = 14
private val CHIP_TITLES = FX_CHIPS.map { it.title } + listOf("Recent", "Favorites", "Saved")

const val CHIP_STICKERS = 10

@Composable
fun EffectsLibraryPanel(
    library: Library, userItems: List<LibItem>, favorites: List<String>, recents: List<String>,
    inStackKeys: Set<String>, startChip: Int, thumbTick: Int,
    onBack: () -> Unit, onGrade: () -> Unit, onSavePreset: () -> Unit, onImport: () -> Unit,
    onAdd: (LibItem) -> Unit, onFavorite: (LibItem) -> Unit, onDeleteUser: (LibItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var chip by remember(startChip) { mutableIntStateOf(startChip) }
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val shown: List<LibItem> = remember(chip, q, library, userItems, favorites.toList(), recents.toList(), thumbTick) {
        when {
            q.isNotEmpty() -> library.all.filter { it.name.contains(q, ignoreCase = true) }.take(300)
            chip == CHIP_RECENT -> recents.mapNotNull { library.byKey[it] }
            chip == CHIP_FAV -> favorites.mapNotNull { library.byKey[it] }
            chip == CHIP_SAVED -> userItems
            else -> FX_CHIPS.getOrNull(chip)?.pick?.invoke(library) ?: emptyList()
        }
    }

    Column(modifier.fillMaxSize()) {
        PanelHeader("Effects Library", onBack) {
            IconBtn(if (searchOpen) Ic.Close else Ic.Search, { searchOpen = !searchOpen; if (!searchOpen) query = "" }, size = 36.dp, bg = Color.Transparent)
            IconBtn(Ic.Bookmark, onSavePreset, size = 36.dp, bg = Color.Transparent)
            IconBtn(Ic.Palette, onGrade, size = 36.dp, bg = Color.Transparent)
        }
        if (searchOpen) {
            BasicTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                textStyle = TextStyle(color = C.TextHi, fontSize = 13.sp), cursorBrush = SolidColor(C.RedHi),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).height(36.dp).clip(RoundedCornerShape(50)).background(Color(0x14FFFFFF)).padding(horizontal = 14.dp, vertical = 9.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text("Cari efek, LUT, stiker…", color = C.TextLo, fontSize = 13.sp)
                        inner()
                    }
                }
            )
        } else {
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CHIP_TITLES.forEachIndexed { i, t -> item { SelChip(t, chip == i, { chip = i }, height = 26.dp, fontSize = 11) } }
            }
        }
        if (!searchOpen && chip == CHIP_SAVED) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                RedPillButton("＋ Impor preset", onImport, Modifier.width(150.dp), height = 32.dp)
                Text("XML · JSON · ALP · ZIP", color = C.TextLo, fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp))
            }
        }
        if (library.sections.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("Memuat pustaka…", color = C.TextLo, fontSize = 12.sp) }
        } else if (shown.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(
                    when {
                        q.isNotEmpty() -> "Tidak ada hasil untuk \"$q\""
                        chip == CHIP_FAV -> "Belum ada favorit. Tekan lama sebuah item untuk menyimpannya."
                        chip == CHIP_RECENT -> "Belum ada riwayat."
                        chip == CHIP_SAVED -> "Belum ada preset. Ketuk \"Impor preset\" lalu pilih file .xml / .json / .alp"
                        else -> "Kosong"
                    }, color = C.TextLo, fontSize = 12.sp, textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                gridItems(shown.distinctBy { it.key }, key = { it.key }) { it0 ->
                    FxTile(
                        it0, selected = it0.key in inStackKeys, fav = favorites.contains(it0.key),
                        onTap = { onAdd(it0) },
                        onLong = { if (chip == CHIP_SAVED && q.isEmpty()) onDeleteUser(it0) else onFavorite(it0) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FxTile(item: LibItem, selected: Boolean, fav: Boolean, onTap: () -> Unit, onLong: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.75f).clip(shape)
            .background(if (selected) Brush.verticalGradient(listOf(Color(0xFF8E1424), Color(0xFF4A0B14))) else Brush.verticalGradient(listOf(Color(0xFF1F1819), Color(0xFF110C0D))))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) C.Red else Color(0x1FFFFFFF), shape)
            .pointerInput(item.key) { detectTapGestures(onTap = { onTap() }, onLongPress = { onLong() }) }
    ) {
        val sticker = item.kind == StackItem.Kind.STICKER
        if (item.thumb != 0) {
            Image(
                painterResource(item.thumb), item.name,
                Modifier.fillMaxSize().padding(if (sticker) 10.dp else 0.dp).alpha(if (selected && !sticker) 0.55f else 1f),
                contentScale = if (sticker) ContentScale.Fit else ContentScale.Crop
            )
        } else {
            val path = item.thumbPath
            val bmp by produceState<ImageBitmap?>(null, path) {
                value = if (path == null) null else withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
            }
            val b = bmp
            if (b != null) Image(b, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Box(Modifier.fillMaxSize().background(BrandBrush), contentAlignment = Alignment.Center) { Icon24(Ic.Spark, tint = Color.White, size = 24.dp) }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))).padding(top = 16.dp, bottom = 5.dp, start = 6.dp, end = 6.dp)) {
            Text(item.name, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (fav) Box(Modifier.align(Alignment.TopEnd).padding(5.dp)) { Icon24(Ic.Star, tint = C.Gold, size = 14.dp) }
    }
}

// ================================================================== Move & Transform

private val ANCHORS = listOf("Top Left", "Top", "Top Right", "Left", "Center", "Right", "Bottom Left", "Bottom", "Bottom Right")

@Composable
fun TransformPanel(
    item: StackItem?, onChange: ((StackItem) -> StackItem) -> Unit,
    onBack: () -> Unit, onToggle: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier
) {
    var anchor by remember { mutableIntStateOf(4) }
    var anchorMenu by remember { mutableStateOf(false) }
    val xf = item?.isSticker == true            // posisi, skala, rotasi hanya berlaku untuk stiker
    val it0 = item
    Column(modifier.fillMaxSize()) {
        PanelHeader("Move & Transform", onBack) {
            if (it0 != null) {
                IconBtn(Ic.Power, onToggle, size = 36.dp, bg = Color.Transparent, tint = if (it0.enabled) C.RedHi else C.TextLo)
                IconBtn(Ic.Trash, onDelete, size = 36.dp, bg = Color.Transparent, tint = C.Danger)
            }
        }
        if (it0 == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Pilih lapisan dulu. Tambahkan stiker lewat Shapes, lalu atur posisi, skala, dan rotasinya di sini.", color = C.TextLo, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            return@Column
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (!xf) Text("Posisi, skala, dan rotasi hanya untuk stiker. Opasitas berlaku untuk semua lapisan.", color = C.TextLo, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            Text("Position", color = Color(0xFFE9E4E4), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("X", color = C.TextLo, fontSize = 12.sp)
                Stepper("${(it0.posX * 100f).roundToInt()}", { onChange { s -> s.copy(posX = (s.posX - 0.01f).coerceIn(-1.3f, 1.3f)) } }, { onChange { s -> s.copy(posX = (s.posX + 0.01f).coerceIn(-1.3f, 1.3f)) } }, Modifier.weight(1f), enabled = xf)
                Text("Y", color = C.TextLo, fontSize = 12.sp)
                Stepper("${(it0.posY * 100f).roundToInt()}", { onChange { s -> s.copy(posY = (s.posY - 0.01f).coerceIn(-1.3f, 1.3f)) } }, { onChange { s -> s.copy(posY = (s.posY + 0.01f).coerceIn(-1.3f, 1.3f)) } }, Modifier.weight(1f), enabled = xf)
            }
            Spacer(Modifier.height(8.dp))
            RefSlider("Scale", String.format(Locale.US, "%.2f", it0.size / 0.30f), it0.size / 0.30f, 0.2f..5f, { v -> onChange { s -> s.copy(size = (v * 0.30f).coerceIn(0.04f, 1.8f)) } }, enabled = xf)
            RefSlider("Rotation", String.format(Locale.US, "%.0f°", it0.rotation * 180f / PI.toFloat()), it0.rotation * 180f / PI.toFloat(), -180f..180f, { v -> onChange { s -> s.copy(rotation = v * PI.toFloat() / 180f) } }, enabled = xf)
            Text("Anchor Point", color = Color(0xFFE9E4E4), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Row(
                        Modifier.width(150.dp).height(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF191416)).border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp))
                            .clickable { anchorMenu = true }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ANCHORS[anchor], color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        Icon24(Ic.Down, tint = Color(0xFFE9E4E4), size = 16.dp)
                    }
                    DropdownMenu(expanded = anchorMenu, onDismissRequest = { anchorMenu = false }, modifier = Modifier.background(C.Card)) {
                        ANCHORS.forEachIndexed { i, a -> DropdownMenuItem(text = { Text(a, color = Color.White, fontSize = 13.sp) }, onClick = { anchor = i; anchorMenu = false }) }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF191416)).border(1.dp, Color(0x55FF2A40), RoundedCornerShape(8.dp))
                        .clickable { anchor = (anchor + 1) % ANCHORS.size },
                    contentAlignment = Alignment.Center
                ) { Icon24(Ic.Right, tint = C.Red, size = 16.dp) }
            }
            Spacer(Modifier.height(8.dp))
            RefSlider("Opacity", "${(it0.intensity * 100f).roundToInt()}%", it0.intensity, 0f..1f, { v -> onChange { s -> s.copy(intensity = v) } })
            Spacer(Modifier.height(10.dp))
        }
    }
}

// ================================================================== Color Grading

val GRADE_NAMES = listOf("Exposure", "Contrast", "Saturation", "Highlights", "Shadows", "Temperature")

@Composable
fun GradingPanel(values: FloatArray, onChange: (Int, Float) -> Unit, onReset: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        PanelHeader("Color Grading", onBack) {
            Text("Reset", color = C.RedHi, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onReset).padding(horizontal = 10.dp, vertical = 6.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // kotak gradasi: geser kanan-kiri = Saturation, atas-bawah = Exposure
            Box(
                Modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectDragGestures(onDragStart = { o ->
                            onChange(2, (o.x / size.width * 200f - 100f).coerceIn(-100f, 100f)); onChange(0, (100f - o.y / size.height * 200f).coerceIn(-100f, 100f))
                        }) { ch, _ ->
                            ch.consume()
                            onChange(2, (ch.position.x / size.width * 200f - 100f).coerceIn(-100f, 100f)); onChange(0, (100f - ch.position.y / size.height * 200f).coerceIn(-100f, 100f))
                        }
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.horizontalGradient(listOf(Color(0xFF4A2A30), Color(0xFFD01F35))))
                    drawRect(Brush.verticalGradient(listOf(Color(0x00000000), Color(0xCC000000))))
                    val k = Offset((values[2] + 100f) / 200f * size.width, (1f - (values[0] + 100f) / 200f) * size.height)
                    drawCircle(Color.White, 6.dp.toPx(), k, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                }
                Text("${values[5].roundToInt()}", color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopEnd).padding(5.dp))
            }
            Spacer(Modifier.height(12.dp))
            // roda warna: geser kanan-kiri = Temperature
            Box(
                Modifier.size(112.dp).pointerInput(Unit) {
                    detectDragGestures(onDragStart = { o -> onChange(5, ((o.x / size.width) * 200f - 100f).coerceIn(-100f, 100f)) }) { ch, _ ->
                        ch.consume(); onChange(5, ((ch.position.x / size.width) * 200f - 100f).coerceIn(-100f, 100f))
                    }
                }
            ) { ColorWheel(values[5] / 100f, 0f, Modifier.fillMaxSize()) }
            Spacer(Modifier.height(10.dp))
            GRADE_NAMES.forEachIndexed { i, n ->
                RefSlider(n, "${values[i].roundToInt()}", values[i], -100f..100f, { v -> onChange(i, v) })
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
