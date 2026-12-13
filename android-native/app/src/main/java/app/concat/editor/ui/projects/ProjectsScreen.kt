// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.concat.editor.ui.projects

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import app.concat.editor.ui.components.popIn
import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.IOException
import app.concat.editor.R
import androidx.compose.ui.res.stringResource
import android.graphics.BitmapFactory
import android.os.StatFs
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.concat.editor.api.ProjectInfo
import app.concat.editor.concat
import app.concat.editor.ui.components.ChoiceChip
import app.concat.editor.ui.components.ConcatIcon
import app.concat.editor.ui.components.IconAction
import app.concat.editor.ui.icons.ConcatIcons
import app.concat.editor.ui.secondsLabel
import app.concat.editor.ui.theme.ConcatColors
import app.concat.editor.ui.theme.ConcatType
import app.concat.editor.ui.theme.Radii
import app.concat.editor.ui.theme.Spacing
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import app.concat.editor.api.TemplateCard

/** One project's card: its recents entry, its frame and its length when the editor left them. */
data class ProjectCard(val info: ProjectInfo, val thumbnail: ImageBitmap?, val duration: Double?)

data class ProjectsUi(
    val projects: List<ProjectCard> = emptyList(),
    val loading: Boolean = true,
    val message: String? = null,
    val fake: Boolean = false,
    /** What the projects take on disk, and the size of the storage they live on. */
    val usedBytes: Long = 0,
    val totalBytes: Long = 0,
)

private const val THUMBNAIL = ".concat-thumb.png"
private const val CARD = ".concat-card.json"

class ProjectsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.concat
    private val _ui = MutableStateFlow(ProjectsUi())
    val ui: StateFlow<ProjectsUi> = _ui

    fun reload() {
        viewModelScope.launch {
            try {
                val list = app.api.listProjects()
                val cards = withContext(Dispatchers.IO) {
                    list.filter { File(it.path).isDirectory }.map { info -> card(info) }
                }
                val (used, total) = withContext(Dispatchers.IO) {
                    val used = list.filter { File(it.path).isDirectory }.sumOf { project ->
                        File(project.path).walkTopDown().filter { f -> f.isFile }.sumOf { f -> f.length() }
                    }
                    val total = try {
                        StatFs(app.projectsDir.absolutePath).totalBytes
                    } catch (_: Exception) {
                        0L
                    }
                    used to total
                }
                _ui.update { it.copy(projects = cards, loading = false, fake = app.api.engine.isFake, usedBytes = used, totalBytes = total) }
            } catch (error: Exception) {
                _ui.update { it.copy(loading = false, message = error.message) }
            }
        }
    }

    /** The frame the editor left in the folder; the in-memory engine paints one on asking. */
    private suspend fun card(info: ProjectInfo): ProjectCard {
        val folder = File(info.path)
        val thumb = File(folder, THUMBNAIL)
        if (!thumb.exists() && app.api.engine.isFake) {
            try {
                app.api.previewFrameTo(info.path, 0.5, thumb.absolutePath, 270, (270.0 * info.height / info.width.coerceAtLeast(1)).toInt())
            } catch (_: Exception) {
            }
        }
        val image = if (thumb.exists()) {
            try {
                BitmapFactory.decodeFile(thumb.absolutePath)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        val duration = try {
            File(folder, CARD).takeIf { it.exists() }?.let { JSONObject(it.readText()).optDouble("duration").takeIf { d -> !d.isNaN() && d > 0 } }
        } catch (_: Exception) {
            null
        }
        return ProjectCard(info, image, duration)
    }

    /** A new project with the frame size and rate the New project screen chose, then [onOpen] with its folder. */
    fun create(name: String, width: Int, height: Int, fps: Int, onOpen: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val path = app.api.createProject(app.projectsDir.absolutePath, name.trim(), width, height, fps)
                onOpen(path)
            } catch (error: Exception) {
                _ui.update { it.copy(message = error.message) }
            }
        }
    }

    /**
     * A new project from the XML an Alight Motion project exports: the file copied in, `project.importXml`,
     * the document saved, then [onOpen] with the folder.
     */
    fun importAlightXml(uri: Uri, onOpen: (String) -> Unit) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val (file, title) = withContext(Dispatchers.IO) {
                    var shown = ""
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) shown = it.getString(0) ?: ""
                    }
                    val target = File(context.cacheDir, "alight-${System.currentTimeMillis()}.xml")
                    val input = context.contentResolver.openInputStream(uri) ?: throw IOException("The provider would not open $uri")
                    input.use { stream -> target.outputStream().use { stream.copyTo(it, 1 shl 20) } }
                    target to shown.substringBeforeLast('.').ifBlank { "Alight Motion project" }
                }
                try {
                    val name = uniqueName(title)
                    val path = app.api.importAlightXml(app.projectsDir.absolutePath, name, file.absolutePath)
                    app.api.close(path, save = true)
                    onOpen(path)
                } finally {
                    file.delete()
                }
            } catch (error: Exception) {
                _ui.update { it.copy(message = error.message ?: context.getString(R.string.phoneProjects_importXmlFailed)) }
            }
        }
    }

    /** A new name: open, `project.save` with the name, close. */
    fun rename(project: ProjectInfo, name: String) {
        viewModelScope.launch {
            try {
                app.api.open(project.path)
                app.api.rename(project.path, name.trim())
                app.api.close(project.path, save = false)
            } catch (error: Exception) {
                _ui.update { it.copy(message = error.message) }
            }
            reload()
        }
    }

    /** The folder copied beside itself, then renamed as a project of its own. */
    fun duplicate(project: ProjectInfo) {
        viewModelScope.launch {
            try {
                val source = File(project.path)
                val name = uniqueName(getApplication<Application>().getString(R.string.phoneProjects_copyName, project.name))
                val target = File(source.parentFile, name.replace(Regex("[^A-Za-z0-9 _.-]"), "_"))
                withContext(Dispatchers.IO) { source.copyRecursively(target, overwrite = false) }
                app.api.open(target.absolutePath)
                app.api.rename(target.absolutePath, name)
                app.api.close(target.absolutePath, save = false)
            } catch (error: Exception) {
                _ui.update { it.copy(message = error.message ?: getApplication<Application>().getString(R.string.phoneProjects_copyFailed)) }
            }
            reload()
        }
    }

    /** The project packed into a template, as the window's Save as template does: open, `template.save`, close. */
    fun saveTemplate(project: ProjectInfo) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                app.api.open(project.path)
                val saved = try {
                    app.api.saveTemplate(project.path, project.name)
                } finally {
                    app.api.close(project.path, save = false)
                }
                _ui.update {
                    it.copy(
                        message = if (saved.slots.isEmpty()) context.getString(R.string.phoneTemplates_savedNoSlots, saved.name)
                        else context.getString(R.string.studio_savedTemplate, saved.name),
                    )
                }
            } catch (error: Exception) {
                _ui.update { it.copy(message = error.message) }
            }
        }
    }

    private fun uniqueName(base: String): String {
        val taken = _ui.value.projects.map { it.info.name }.toSet()
        if (base !in taken) return base
        var n = 2
        while ("$base $n" in taken) n++
        return "$base $n"
    }

    fun delete(project: ProjectInfo) {
        viewModelScope.launch {
            try {
                try {
                    app.api.close(project.path, save = false)
                } catch (_: Exception) {
                }
                withContext(Dispatchers.IO) { File(project.path).deleteRecursively() }
            } catch (error: Exception) {
                _ui.update { it.copy(message = error.message) }
            }
            reload()
        }
    }

    fun dismissMessage() = _ui.update { it.copy(message = null) }
}

/**
 * Home: the brand bar, Create new project, the project you were last in, the
 * recent projects and the featured templates, with Home, Templates and Settings
 * along the bottom. "See all" turns the recent projects into a sortable grid;
 * a long press on a card renames, duplicates, saves as a template or deletes it.
 * New project is a screen of its own (NewProjectScreen).
 */
@Composable
fun ProjectsScreen(
    onOpen: (path: String, tool: String?) -> Unit,
    onSettings: () -> Unit = {},
    model: ProjectsViewModel = viewModel(),
    templateModel: TemplatesViewModel = viewModel(),
) {
    val ui by model.ui.collectAsStateWithLifecycle()
    val templateUi by templateModel.ui.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var sortByName by rememberSaveable { mutableStateOf(false) }
    var creating by remember { mutableStateOf<String?>(null) }
    var templates by remember { mutableStateOf(false) }
    val pickXml = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model.importAlightXml(uri) { path -> onOpen(path, null) }
    }
    var renaming by remember { mutableStateOf<ProjectInfo?>(null) }
    var deleting by remember { mutableStateOf<ProjectInfo?>(null) }
    LaunchedEffect(Unit) {
        model.reload()
        templateModel.load()
    }
    val sorted = remember(ui.projects, sortByName) {
        if (sortByName) ui.projects.sortedBy { it.info.name.lowercase() } else ui.projects.sortedByDescending { it.info.openedAt }
    }
    val shown = sorted.filter { query.isBlank() || it.info.name.contains(query.trim(), ignoreCase = true) }

    val tool = creating
    if (tool != null) {
        NewProjectScreen(
            onBack = { creating = null },
            onCreate = { name, width, height, fps ->
                creating = null
                model.create(name, width, height, fps) { path -> onOpen(path, tool.ifEmpty { null }) }
            },
        )
    } else {
        Column(
            Modifier.fillMaxSize().background(ConcatColors.page)
                // Two soft pools of the palette's gradient, top right and bottom left.
                .drawBehind {
                    drawRect(Brush.radialGradient(listOf(ConcatColors.emberStart.copy(alpha = 0.22f), Color.Transparent), center = Offset(size.width * 0.85f, 0f), radius = size.width * 0.9f))
                    drawRect(Brush.radialGradient(listOf(ConcatColors.emberEnd.copy(alpha = 0.12f), Color.Transparent), center = Offset(0f, size.height * 0.9f), radius = size.width * 0.8f))
                }
                .safeDrawingPadding(),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(painterResource(R.drawable.vex_logo), contentDescription = null, modifier = Modifier.height(34.dp))
                            Spacer(Modifier.width(Spacing.sm))
                            Row(Modifier.weight(1f)) {
                                val wordmark = ConcatType.display.copy(fontSize = 22.sp, letterSpacing = 0.6.sp)
                                Text("VEXMOTION", style = wordmark.copy(brush = ConcatColors.ember))
                            }
                            IconAction(if (searching) ConcatIcons.Close else ConcatIcons.Search, stringResource(if (searching) R.string.phoneProjects_stopSearching else R.string.phoneCommon_search), {
                                searching = !searching
                                if (!searching) query = ""
                            }, size = 22.dp)
                            IconAction(ConcatIcons.Settings, stringResource(R.string.common_settings), onSettings)
                        }
                        if (ui.fake) {
                            Text(stringResource(R.string.phoneProjects_inMemory), style = ConcatType.caption, color = ConcatColors.fgDim)
                        }
                    }
                }
                if (searching) {
                    item(span = { GridItemSpan(maxLineSpan) }) { SearchField(query) { query = it } }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { StorageCard(ui.projects.size, ui.usedBytes, ui.totalBytes) }
                item(span = { GridItemSpan(maxLineSpan) }) { CreateButton { creating = "" } }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        QuickAction(ConcatIcons.Rows, stringResource(R.string.mediaPane_autoCaptions), Modifier.weight(1f)) { creating = "captions" }
                        QuickAction(ConcatIcons.Waveform, stringResource(R.string.speech_textToSpeech), Modifier.weight(1f)) { creating = "speech" }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    QuickAction(ConcatIcons.Import, stringResource(R.string.phoneProjects_importXml), Modifier.fillMaxWidth()) {
                        pickXml.launch(arrayOf("text/xml", "application/xml", "text/*", "application/octet-stream"))
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(
                        stringResource(R.string.vexHome_recent),
                        action = if (ui.projects.size > 1 || showAll) stringResource(if (showAll) R.string.vexHome_showLess else R.string.vexHome_seeAll) else null,
                        onAction = { showAll = !showAll },
                    )
                }
                if (showAll) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.vexHome_sort), style = ConcatType.label, color = ConcatColors.fgMuted)
                            ChoiceChip(stringResource(R.string.start_sortRecent), selected = !sortByName, onClick = { sortByName = false })
                            ChoiceChip(stringResource(R.string.start_sortName), selected = sortByName, onClick = { sortByName = true })
                        }
                    }
                }
                if (!ui.loading && shown.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            if (ui.projects.isEmpty()) stringResource(R.string.phoneProjects_none) else stringResource(R.string.phoneProjects_noMatch, query),
                            style = ConcatType.body,
                            color = ConcatColors.fgMuted,
                            modifier = Modifier.padding(vertical = Spacing.md),
                        )
                    }
                }
                items(if (showAll) shown else shown.take(6), key = { it.info.path }) { card ->
                    ProjectTile(
                        card,
                        onOpen = { onOpen(card.info.path, null) },
                        onRename = { renaming = card.info },
                        onDuplicate = { model.duplicate(card.info) },
                        onSaveTemplate = { model.saveTemplate(card.info) },
                        onDelete = { deleting = card.info },
                    )
                }

                if (!showAll && query.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(stringResource(R.string.vexHome_featured), action = stringResource(R.string.vexHome_seeAll), onAction = { templates = true })
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (templateUi.templates.isEmpty()) {
                            Text(
                                stringResource(if (templateUi.loading) R.string.phoneCommon_loading else R.string.phoneTemplates_none),
                                style = ConcatType.body,
                                color = ConcatColors.fgMuted,
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                listItems(templateUi.templates.take(8), key = { it.path }) { template ->
                                    FeaturedTemplateTile(template) { templates = true }
                                }
                            }
                        }
                    }
                }
            }
            HomeNavBar(onTemplates = { templates = true }, onSettings = onSettings)
        }
    }

    renaming?.let { project ->
        NameDialog(stringResource(R.string.phoneProjects_renameProject), project.name, stringResource(R.string.phoneCommon_rename), onDismiss = { renaming = null }) {
            model.rename(project, it)
            renaming = null
        }
    }
    deleting?.let { project ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = ConcatColors.launchRaised,
            title = { Text(stringResource(R.string.phoneProjects_deleteTitle, project.name), style = ConcatType.title) },
            text = { Text(stringResource(R.string.phoneProjects_deleteBody), style = ConcatType.body, color = ConcatColors.fgMuted) },
            confirmButton = {
                TextButton(onClick = {
                    model.delete(project)
                    deleting = null
                }) { Text(stringResource(R.string.common_delete), color = ConcatColors.danger) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    if (templates) {
        TemplatesSheet(onDismiss = { templates = false }, onOpen = { path ->
            templates = false
            model.reload()
            onOpen(path, null)
        })
    }
    ui.message?.let { message ->
        AlertDialog(
            onDismissRequest = model::dismissMessage,
            containerColor = ConcatColors.launchRaised,
            confirmButton = { TextButton(onClick = model::dismissMessage) { Text(stringResource(R.string.phoneCommon_ok)) } },
            text = { Text(message) },
        )
    }
}

@Composable
private fun SectionHeader(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = ConcatType.title, color = ConcatColors.fg, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                style = ConcatType.label,
                color = ConcatColors.accent,
                modifier = Modifier.clip(RoundedCornerShape(Radii.sm)).clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            )
        }
    }
}

/** Local Projects (12) and what they take of the phone's storage, with a red bar. */
@Composable
private fun StorageCard(count: Int, usedBytes: Long, totalBytes: Long) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(Radii.lg)
    val share = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    Column(
        Modifier.popIn(0).fillMaxWidth().clip(shape).background(ConcatColors.launchPanel).border(1.dp, ConcatColors.line, shape)
            .padding(horizontal = Spacing.md, vertical = Spacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.vexHome_localProjects, count), style = ConcatType.label, color = ConcatColors.fg, modifier = Modifier.weight(1f))
            if (totalBytes > 0) {
                Text(
                    "${Formatter.formatShortFileSize(context, usedBytes)} / ${Formatter.formatShortFileSize(context, totalBytes)}",
                    style = ConcatType.caption,
                    color = ConcatColors.fgMuted,
                )
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(ConcatColors.launchField)) {
            Box(Modifier.fillMaxWidth(share.coerceAtLeast(0.02f)).fillMaxHeight().clip(CircleShape).background(ConcatColors.ember))
        }
    }
}

/** The one primary action on Home: a wide ember capsule, the words on the left and a round plus on the right. */
@Composable
private fun CreateButton(onClick: () -> Unit) {
    // The gradient drifts slowly across the capsule, so it seems alive.
    val shift by rememberInfiniteTransition(label = "hero").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Reverse),
        label = "shift",
    )
    val brush = Brush.linearGradient(
        listOf(ConcatColors.emberStart, ConcatColors.emberEnd, ConcatColors.emberStart),
        start = Offset(-400f + 800f * shift, 0f),
        end = Offset(400f + 800f * shift, 400f),
    )
    Row(
        Modifier.popIn(70).fillMaxWidth().height(96.dp).clip(RoundedCornerShape(Radii.xl)).background(brush)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.vexHome_newProject), style = ConcatType.title.copy(fontSize = 22.sp), color = ConcatColors.onAccent)
            Spacer(Modifier.height(2.dp))
            Text(stringResource(R.string.vexHome_newProjectHint), style = ConcatType.caption, color = ConcatColors.onAccent.copy(alpha = 0.85f))
        }
        Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            ConcatIcon(ConcatIcons.Plus, tint = ConcatColors.onAccent, size = 30.dp)
        }
    }
}

@Composable
private fun FeaturedTemplateTile(template: TemplateCard, onClick: () -> Unit) {
    val poster = remember(template.poster) { template.poster?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
    val shape = RoundedCornerShape(Radii.lg)
    Column(Modifier.width(132.dp).clip(shape).clickable(onClick = onClick)) {
        val frame = Modifier.fillMaxWidth().aspectRatio(0.75f).clip(shape).border(1.dp, ConcatColors.line, shape)
        if (poster != null) {
            Image(poster, contentDescription = null, modifier = frame, contentScale = ContentScale.Crop)
        } else {
            Box(frame.background(ConcatColors.launchRaised), contentAlignment = Alignment.Center) {
                ConcatIcon(ConcatIcons.Slot, tint = ConcatColors.fgDim, size = 24.dp)
            }
        }
        Text(template.name, style = ConcatType.label, color = ConcatColors.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun HomeNavBar(onTemplates: () -> Unit, onSettings: () -> Unit) {
    val shape = RoundedCornerShape(36.dp)
    Box(Modifier.fillMaxWidth().background(ConcatColors.page).padding(horizontal = Spacing.xl, vertical = Spacing.md)) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).clip(shape).background(ConcatColors.launchRaised).border(1.dp, ConcatColors.line, shape)
                .padding(horizontal = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            NavItem(ConcatIcons.Film, stringResource(R.string.vexHome_navHome), selected = true, modifier = Modifier, onClick = {})
            NavItem(ConcatIcons.Slot, stringResource(R.string.mediaPane_templates), selected = false, modifier = Modifier, onClick = onTemplates)
            NavItem(ConcatIcons.Settings, stringResource(R.string.common_settings), selected = false, modifier = Modifier, onClick = onSettings)
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pill = RoundedCornerShape(26.dp)
    Row(
        modifier.height(48.dp).clip(pill)
            .background(if (selected) ConcatColors.ember else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
            .clickable(role = Role.Tab, onClickLabel = label, onClick = onClick)
            .padding(horizontal = if (selected) 18.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        ConcatIcon(icon, tint = if (selected) ConcatColors.onAccent else ConcatColors.fgMuted, size = 24.dp, label = if (selected) null else label)
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Text(label, style = ConcatType.label, color = ConcatColors.onAccent, maxLines = 1)
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Radii.lg)
    Row(
        modifier.height(52.dp).clip(shape).background(ConcatColors.launchPanel).border(1.dp, ConcatColors.line, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConcatIcon(icon, tint = if (enabled) ConcatColors.accent else ConcatColors.fgDim, size = 20.dp)
        Spacer(Modifier.width(Spacing.sm))
        Text(label, style = ConcatType.label, color = if (enabled) ConcatColors.fg else ConcatColors.fgDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        textStyle = ConcatType.body.copy(color = ConcatColors.fg),
        cursorBrush = SolidColor(ConcatColors.accent),
        decorationBox = { field ->
            Row(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(ConcatColors.launchPanel)
                    .border(1.dp, ConcatColors.line, RoundedCornerShape(24.dp)).padding(horizontal = Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ConcatIcon(ConcatIcons.Search, tint = ConcatColors.fgDim, size = 20.dp)
                Spacer(Modifier.width(Spacing.sm))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(stringResource(R.string.start_searchProjects), style = ConcatType.body, color = ConcatColors.fgDim)
                    field()
                }
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProjectTile(card: ProjectCard, onOpen: () -> Unit, onRename: () -> Unit, onDuplicate: () -> Unit, onSaveTemplate: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val project = card.info
    Column(
        modifier.popIn(140).clip(RoundedCornerShape(Radii.lg)).combinedClickable(
            onClick = onOpen,
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menu = true
            },
            onLongClickLabel = stringResource(R.string.trackHeader_more),
        ),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.82f).clip(RoundedCornerShape(Radii.lg)).background(ConcatColors.launchPanel).border(1.dp, ConcatColors.line, RoundedCornerShape(Radii.lg))) {
            if (card.thumbnail != null) {
                Image(card.thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier.fillMaxSize().background(ConcatColors.launchRaised),
                    contentAlignment = Alignment.Center,
                ) { ConcatIcon(ConcatIcons.Film, tint = Color.White.copy(alpha = 0.5f), size = 24.dp) }
            }
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
                    .padding(start = 12.dp, end = 12.dp, top = 28.dp, bottom = 10.dp),
            ) {
                Text(project.name, style = ConcatType.label.copy(fontSize = ConcatType.body.fontSize), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    card.duration?.let { "\u2022 ${secondsLabel(it)}" } ?: openedLabel(project.openedAt),
                    style = ConcatType.caption.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
            Box(Modifier.align(Alignment.TopEnd)) {
                IconAction(ConcatIcons.More, stringResource(R.string.trackHeader_more), { menu = true }, tint = Color.White, size = 20.dp, box = 36.dp)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = ConcatColors.launchRaised) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.phoneCommon_rename)) }, leadingIcon = { ConcatIcon(ConcatIcons.TextMark, size = 20.dp) }, onClick = {
                        menu = false
                        onRename()
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.studio_duplicate)) }, leadingIcon = { ConcatIcon(ConcatIcons.Copy, size = 20.dp) }, onClick = {
                        menu = false
                        onDuplicate()
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.phoneTemplates_saveAs)) }, leadingIcon = { ConcatIcon(ConcatIcons.Slot, size = 20.dp) }, onClick = {
                        menu = false
                        onSaveTemplate()
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.common_delete), color = ConcatColors.danger) }, leadingIcon = { ConcatIcon(ConcatIcons.Trash, tint = ConcatColors.danger, size = 20.dp) }, onClick = {
                        menu = false
                        onDelete()
                    })
                }
            }
        }
    }
}

/** When it was last opened: recents give milliseconds (the in-memory engine) or seconds (the engine). */
private fun openedLabel(openedAt: Long): String {
    if (openedAt <= 0) return ""
    val ms = if (openedAt < 100_000_000_000L) openedAt * 1000 else openedAt
    return DateUtils.getRelativeTimeSpanString(ms, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
}

@Composable
private fun NameDialog(title: String, current: String, action: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var name by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ConcatColors.launchRaised,
        title = { Text(title, style = ConcatType.title) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onDone(name) }, enabled = name.isNotBlank()) { Text(action) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}
