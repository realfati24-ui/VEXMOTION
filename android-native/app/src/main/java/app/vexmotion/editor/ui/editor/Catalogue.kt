// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.vexmotion.editor.ui.editor

import android.app.Application
import androidx.annotation.StringRes
import app.vexmotion.editor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.Image
import app.vexmotion.editor.ui.components.RulerSlider
import app.vexmotion.editor.ui.theme.Radii
import app.vexmotion.editor.ui.theme.VexmotionColors
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import app.vexmotion.editor.ui.icons.VexmotionIcons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.vexmotion.editor.api.AppliedEffect
import app.vexmotion.editor.api.Clip
import app.vexmotion.editor.api.ClipKind
import app.vexmotion.editor.api.PackageInfo
import app.vexmotion.editor.api.ParamInfo
import app.vexmotion.editor.vexmotion
import app.vexmotion.editor.ui.Palette
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class CatalogueUi(
    val packages: List<PackageInfo> = emptyList(),
    val loaded: Boolean = false,
    val error: String? = null,
    /** The packages applied last, newest first, kept between sessions. */
    val recent: List<String> = emptyList(),
)

/** Every package the build knows (`catalogue.list`), read once per editor. */
class CatalogueViewModel(application: Application) : AndroidViewModel(application) {
    private val api = application.vexmotion.api
    private val prefs = application.getSharedPreferences("vexmotion_catalogue", android.content.Context.MODE_PRIVATE)
    private val _ui = MutableStateFlow(CatalogueUi(recent = prefs.getString(RECENT, "").orEmpty().split(',').filter { it.isNotBlank() }))
    val ui: StateFlow<CatalogueUi> = _ui

    /** Notes [id] as the package applied last. */
    fun used(id: String) {
        val next = (listOf(id) + _ui.value.recent.filter { it != id }).take(RECENT_KEPT)
        _ui.update { it.copy(recent = next) }
        prefs.edit().putString(RECENT, next.joinToString(",")).apply()
    }

    fun load() {
        if (_ui.value.loaded && _ui.value.error == null) return
        viewModelScope.launch {
            try {
                val packages = api.catalogue()
                _ui.update { it.copy(packages = packages, loaded = true, error = null) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(loaded = true, error = error.message ?: getApplication<Application>().getString(R.string.phoneCatalogue_didNotLoad)) }
            }
        }
    }

    fun find(id: String): PackageInfo? = _ui.value.packages.firstOrNull { it.id == id }

    private companion object {
        const val RECENT = "recent"
        const val RECENT_KEPT = 8
    }
}

/** Which packages a sheet shows, and what it is called. */
enum class Shelf(@StringRes val title: Int) {
    Effects(R.string.common_effects),
    Filters(R.string.mediaPane_filters),
    Transitions(R.string.mediaPane_transitions),
}

/** The package kinds a shelf offers for [clip]. */
fun Shelf.kinds(clip: Clip?): List<String> = when (this) {
    Shelf.Effects -> when (clip?.kind) {
        ClipKind.Audio -> listOf("audio")
        ClipKind.Video -> listOf("effect", "audio")
        else -> listOf("effect")
    }
    Shelf.Filters -> listOf("filter")
    Shelf.Transitions -> listOf("transition")
}

/**
 * A shelf of the catalogue: Browse, a searchable grid grouped by
 * category, where a tap applies the package to the selected clip; and
 * Adjust, the selected clip's chain links of this shelf's kinds, each
 * with sliders from its parameters that change the picture as they move.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogueSheet(shelf: Shelf, catalogue: CatalogueViewModel, editor: EditorViewModel, adjustFirst: Boolean, onDismiss: () -> Unit, initialCategory: String? = null) {
    val state by catalogue.ui.collectAsStateWithLifecycle()
    val editorUi by editor.ui.collectAsStateWithLifecycle()
    val clip = editorUi.view?.clip(editorUi.selected)
    val kinds = shelf.kinds(clip)
    var tab by remember { mutableStateOf(if (adjustFirst) 1 else 0) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory) }
    LaunchedEffect(Unit) { catalogue.load() }

    // The Effects shelf offers the Alight Motion-style set (`vexmotion.fx-*`), the Motion presets and Camera 3D;
    // the older effects stay installed, so a project that uses one still opens and plays, but are not offered.
    val offered = state.packages.filter { pkg ->
        pkg.kind in kinds && (pkg.kind != "effect" || pkg.id.startsWith("vexmotion.fx-") || pkg.category == "Motion" || pkg.category == "Camera 3D")
    }
    val shown = offered.filter { pkg ->
        (category == null || pkg.category == category) &&
            (query.isBlank() || listOf(pkg.name, pkg.category, pkg.description).any { it.contains(query.trim(), ignoreCase = true) })
    }
    val categories = offered.map { it.category }.distinct().sorted()
    val applied = clip?.let { c -> (c.videoEffects + c.filters).map { it.id }.toSet() }.orEmpty()
    val recent = if (query.isBlank() && category == null) state.recent.mapNotNull { id -> offered.firstOrNull { it.id == id } } else emptyList()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = VexmotionColors.launchPanel,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetTitle(stringResource(shelf.title))
            TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.export_browse)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.common_adjust)) }, enabled = clip != null)
            }
            if (tab == 0) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(VexmotionIcons.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    placeholder = { Text(stringResource(R.string.phoneCatalogue_search, stringResource(shelf.title).lowercase())) },
                )
                ChoiceChips(listOf<String?>(null) + categories, category, { it ?: stringResource(R.string.common_all) }) { category = it }
                when {
                    !state.loaded -> SectionLabel(stringResource(R.string.phoneCommon_loading))
                    state.error != null -> SectionLabel(state.error ?: "")
                    shown.isEmpty() -> SectionLabel(stringResource(R.string.phoneCatalogue_nothingMatches))
                }
                if (shelf != Shelf.Transitions && clip == null) SectionLabel(stringResource(R.string.phoneCatalogue_selectToApply))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(84.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (recent.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "header-recent") {
                            Text(stringResource(R.string.catalogue_recent), color = Palette.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                        }
                        items(recent, key = { "recent-${it.id}" }) { pkg ->
                            PackageTile(pkg, enabled = clip != null || shelf == Shelf.Transitions, applied = pkg.id in applied) {
                                catalogue.used(pkg.id)
                                editor.applyPackage(pkg.kind, pkg.id, pkg.name)
                                if (pkg.params.any { it.sliderable }) tab = 1
                            }
                        }
                    }
                    for ((group, packages) in shown.groupBy { it.category }.toSortedMap()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "header-$group") {
                            Text(group, color = Palette.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                        }
                        items(packages, key = { it.id }) { pkg ->
                            PackageTile(pkg, enabled = clip != null || shelf == Shelf.Transitions, applied = pkg.id in applied) {
                                catalogue.used(pkg.id)
                                editor.applyPackage(pkg.kind, pkg.id, pkg.name)
                                if (pkg.params.any { it.sliderable }) tab = 1
                            }
                        }
                    }
                }
            } else {
                AdjustChain(clip, kinds, catalogue, editor)
            }
            Spacer(Modifier.navigationBarsPadding().padding(bottom = 8.dp))
        }
    }
}

/** The drawable showing a catalogue category (`cat_<category>`), or 0 when the build has none. */
private fun categoryArt(context: android.content.Context, category: String): Int {
    val slug = category.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
    return context.resources.getIdentifier("cat_$slug", "drawable", context.packageName)
}

@Composable
private fun PackageTile(pkg: PackageInfo, enabled: Boolean, applied: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Radii.md)
    Column(
        Modifier.clip(shape).clickable(enabled = enabled, onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // A picture tile, as in Alight Motion: the effect drawn over a sample photo. A red outline and tick mark what the clip already has.
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(shape)
                .background(if (enabled) VexmotionColors.raised else VexmotionColors.well)
                .border(if (applied) 2.dp else 1.dp, if (applied) VexmotionColors.accent else VexmotionColors.line, shape),
            contentAlignment = Alignment.Center,
        ) {
            val context = LocalContext.current
            val own = remember(pkg.id) { packageIconRes(context, pkg.id) }
            val art = remember(pkg.category) { categoryArt(context, pkg.category) }
            if (own != 0) {
                // The package's own picture: the effect drawn over the sample photo (a glyph for a sound).
                Image(
                    painterResource(own),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (enabled) 1f else 0.4f,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (art != 0) {
                // The category's picture, cropped differently for each package so a shelf is not a wall of one image.
                val seed = pkg.id.hashCode()
                val fx = 0.1f + ((seed ushr 3) and 0xFF) / 255f * 0.8f
                val fy = 0.1f + ((seed ushr 11) and 0xFF) / 255f * 0.8f
                Image(
                    painterResource(art),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (enabled) 1f else 0.4f,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = 1.7f
                        scaleY = 1.7f
                        transformOrigin = TransformOrigin(fx, fy)
                    },
                )
                if (applied) Box(Modifier.fillMaxSize().background(VexmotionColors.accentSoft))
            } else {
                Text(
                    pkg.name.take(2),
                    color = if (applied) VexmotionColors.accent else if (enabled) VexmotionColors.fg else VexmotionColors.fgDim,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (applied) {
                Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).clip(CircleShape).background(VexmotionColors.accent), contentAlignment = Alignment.Center) {
                    Text("\u2713", color = VexmotionColors.onAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(pkg.name, color = if (enabled) Palette.text else VexmotionColors.fgDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** The selected clip's links of [kinds], newest first, each with its knobs. */
@Composable
private fun AdjustChain(clip: Clip?, kinds: List<String>, catalogue: CatalogueViewModel, editor: EditorViewModel) {
    if (clip == null) {
        SectionLabel(stringResource(R.string.phoneCatalogue_selectToAdjust))
        return
    }
    // (field, index in that chain, link): indices are the chain's own, as updateClip replaces it whole.
    val links = buildList {
        if ("audio" in kinds) clip.filters.forEachIndexed { i, link -> add(Triple("filters", i, link)) }
        clip.videoEffects.forEachIndexed { i, link ->
            val kind = catalogue.find(link.id)?.kind
            val fits = when {
                clip.kind == ClipKind.Transition -> "transition" in kinds
                kind == null -> "effect" in kinds
                else -> kind in kinds
            }
            if (fits) add(Triple("videoEffects", i, link))
        }
    }.reversed()
    if (links.isEmpty()) {
        SectionLabel(stringResource(R.string.phoneCatalogue_nothingApplied))
        return
    }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(links, key = { "${clip.id}/${it.first}/${it.second}/${it.third.id}" }) { (field, index, link) ->
            LinkCard(clip, field, index, link, catalogue.find(link.id), editor, removable = clip.kind != ClipKind.Transition)
        }
    }
}

@Composable
private fun LinkCard(clip: Clip, field: String, index: Int, link: AppliedEffect, pkg: PackageInfo?, editor: EditorViewModel, removable: Boolean) {
    // The sheet's own copy of the knobs, so a drag is not pulled back by replies still on their way.
    val values = remember(clip.id, field, index, link.id) {
        mutableStateMapOf<String, Double>().apply { putAll(link.params) }
    }
    var enabled by remember(clip.id, field, index, link.id) { mutableStateOf(link.enabled) }
    fun send() {
        val out = JSONObject(link.raw.toString())
        val params = JSONObject()
        values.forEach { (key, value) -> params.put(key, value) }
        out.put("params", params).put("enabled", enabled)
        editor.setLink(clip.id, field, index, out)
    }
    // A transition's package and knobs are the clip itself: it is changed by
    // picking another, not adjusted here.
    val adjustable = clip.kind != ClipKind.Transition
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Palette.raised).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = rememberPackageIcon(link.id)
            if (icon != 0) {
                Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                Spacer(Modifier.width(10.dp))
            }
            Text(pkg?.name ?: link.id, color = Palette.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (adjustable) {
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    send()
                })
            }
            if (removable) TextButton(onClick = { editor.removeLink(clip.id, field, index) }) { Text(stringResource(R.string.common_remove)) }
        }
        val params = pkg?.params?.filter { it.sliderable && adjustable }.orEmpty()
        if (params.isEmpty()) SectionLabel(pkg?.description?.ifBlank { null } ?: stringResource(R.string.phoneCatalogue_nothingToAdjust))
        for (param in params) {
            ParamControl(param, values[param.key] ?: param.default) {
                values[param.key] = it
                send()
            }
        }
    }
}

/** One knob: a slider for a number, a switch for a flag, chips for a choice. */
@Composable
private fun ParamControl(param: ParamInfo, value: Double, onChange: (Double) -> Unit) {
    when (param.type) {
        "bool" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(param.label, color = Palette.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Switch(checked = value != 0.0, onCheckedChange = { onChange(if (it) 1.0 else 0.0) })
        }
        "enum" -> Column {
            SectionLabel(param.label)
            val options = param.values.indices.toList()
            val current = param.values.indexOfFirst { it == value }.coerceAtLeast(0)
            ChoiceChips(options, current, { param.labels.getOrNull(it) ?: param.values[it].toString() }) { onChange(param.values[it]) }
        }
        else -> Column {
            val low = param.min.toFloat()
            val high = param.max.toFloat().coerceAtLeast(low + 1e-3f)
            val step = if (param.type == "int") param.step.coerceAtLeast(1.0) else param.step
            val steps = if (step > 0) (((high - low) / step).roundToInt() - 1).coerceIn(0, 200) else 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(param.label, color = Palette.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                val shown = if (param.type == "int" || step >= 1) "%.0f".format(value) else "%.2f".format(value)
                Text("$shown${param.unit}", color = Palette.accent, fontSize = 12.sp)
            }
            RulerSlider(
                value = value.toFloat().coerceIn(low, high),
                onValueChange = { raw -> onChange(raw.toDouble().coerceIn(param.min, param.max)) },
                range = low..high,
                step = step.toFloat(),
                modifier = Modifier.clip(RoundedCornerShape(Radii.md)).background(VexmotionColors.launchRaised),
            )
        }
    }
}
