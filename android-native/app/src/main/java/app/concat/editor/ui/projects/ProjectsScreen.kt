// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.concat.editor.ui.projects

import android.app.Application
import app.concat.editor.R
import androidx.compose.ui.res.stringResource
import android.graphics.BitmapFactory
import android.text.format.DateUtils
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
import app.concat.editor.ui.theme.auroraFrame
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
import app.concat.editor.api.TemplateCard

/** One project's card: its recents entry, its frame and its length when the editor left them. */
data class ProjectCard(val info: ProjectInfo, val thumbnail: ImageBitmap?, val duration: Double?)

data class ProjectsUi(
    val projects: List<ProjectCard> = emptyList(),
    val loading: Boolean = true,
    val message: String? = null,
    val fake: Boolean = false,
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
                _ui.update { it.copy(projects = cards, loading = false, fake = app.api.engine.isFake) }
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
    val latest = ui.projects.maxByOrNull { it.info.openedAt }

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
        Column(Modifier.fillMaxSize().background(ConcatColors.page).safeDrawingPadding()) {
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
                                Text("VEX", style = wordmark, color = ConcatColors.primary)
                                Text("MOTION", style = wordmark, color = ConcatColors.fg)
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
                item(span = { GridItemSpan(maxLineSpan) }) { CreateButton { creating = "" } }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        QuickAction(ConcatIcons.Rows, stringResource(R.string.mediaPane_autoCaptions), Modifier.weight(1f)) { creating = "captions" }
                        QuickAction(ConcatIcons.Waveform, stringResource(R.string.speech_textToSpeech), Modifier.weight(1f)) { creating = "speech" }
                    }
                }

                if (!showAll && query.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader(stringResource(R.string.vexHome_continueEditing)) }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (latest != null) {
                            ContinueCard(latest) { onOpen(latest.info.path, null) }
                        } else if (!ui.loading) {
                            Text(stringResource(R.string.vexHome_continueNone), style = ConcatType.body, color = ConcatColors.fgMuted)
                        }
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
                if (showAll) {
                    items(shown, key = { it.info.path }) { card ->
                        ProjectTile(
                            card,
                            onOpen = { onOpen(card.info.path, null) },
                            onRename = { renaming = card.info },
                            onDuplicate = { model.duplicate(card.info) },
                            onSaveTemplate = { model.saveTemplate(card.info) },
                            onDelete = { deleting = card.info },
                        )
                    }
                } else if (shown.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            listItems(shown.take(8), key = { it.info.path }) { card ->
                                ProjectTile(
                                    card,
                                    onOpen = { onOpen(card.info.path, null) },
                                    onRename = { renaming = card.info },
                                    onDuplicate = { model.duplicate(card.info) },
                                    onSaveTemplate = { model.saveTemplate(card.info) },
                                    onDelete = { deleting = card.info },
                                    modifier = Modifier.width(148.dp),
                                )
                            }
                        }
                    }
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

/** The one primary action on Home, in Primary Red. */
@Composable
private fun CreateButton(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(Radii.lg)).background(ConcatColors.primary)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConcatIcon(ConcatIcons.Plus, tint = ConcatColors.onPrimary, size = 24.dp)
        Spacer(Modifier.width(Spacing.sm))
        Text(stringResource(R.string.vexHome_createProject), style = ConcatType.title, color = ConcatColors.onPrimary)
    }
}

/** The project last opened, with a play button that opens it again. */
@Composable
private fun ContinueCard(card: ProjectCard, onClick: () -> Unit) {
    val project = card.info
    val shape = RoundedCornerShape(Radii.lg)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(ConcatColors.launchPanel).border(1.dp, ConcatColors.line, shape)
            .auroraFrame(corner = Radii.lg, width = 1.2.dp)
            .clickable(onClickLabel = stringResource(R.string.vexHome_continueEditing), onClick = onClick).padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(Radii.md)).background(ConcatColors.launchRaised), contentAlignment = Alignment.Center) {
            if (card.thumbnail != null) {
                Image(card.thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                ConcatIcon(ConcatIcons.Film, tint = ConcatColors.fgDim, size = 24.dp)
            }
        }
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(project.name, style = ConcatType.heading, color = ConcatColors.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(projectMeta(project), style = ConcatType.caption, color = ConcatColors.fgMuted, maxLines = 1)
            Text(openedLabel(project.openedAt), style = ConcatType.caption, color = ConcatColors.fgDim, maxLines = 1)
        }
        Box(Modifier.size(40.dp).clip(CircleShape).background(ConcatColors.primary), contentAlignment = Alignment.Center) {
            ConcatIcon(ConcatIcons.Play, tint = ConcatColors.onPrimary, size = 20.dp)
        }
    }
}

/** `1080x1920 · 30 fps`: the frame and rate the project was made with. */
private fun projectMeta(project: ProjectInfo): String {
    val fps = if (project.rateDen > 0) project.rateNum.toDouble() / project.rateDen else 0.0
    val rate = if (fps % 1.0 == 0.0) fps.toInt().toString() else "%.2f".format(fps)
    return "${project.width}x${project.height} · $rate fps"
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
    Column(Modifier.background(ConcatColors.page)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(ConcatColors.line))
        Row(Modifier.fillMaxWidth()) {
            NavItem(ConcatIcons.Film, stringResource(R.string.vexHome_navHome), selected = true, modifier = Modifier.weight(1f), onClick = {})
            NavItem(ConcatIcons.Slot, stringResource(R.string.mediaPane_templates), selected = false, modifier = Modifier.weight(1f), onClick = onTemplates)
            NavItem(ConcatIcons.Settings, stringResource(R.string.common_settings), selected = false, modifier = Modifier.weight(1f), onClick = onSettings)
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(60.dp).clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ConcatIcon(icon, tint = if (selected) ConcatColors.accent else ConcatColors.fgMuted, size = 24.dp)
        Spacer(Modifier.height(3.dp))
        Text(label, style = ConcatType.caption, color = if (selected) ConcatColors.accent else ConcatColors.fgMuted, maxLines = 1)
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
                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(Radii.md)).background(ConcatColors.launchPanel)
                    .border(1.dp, ConcatColors.line, RoundedCornerShape(Radii.md)).padding(horizontal = Spacing.md),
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
        modifier.clip(RoundedCornerShape(Radii.lg)).combinedClickable(
            onClick = onOpen,
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menu = true
            },
            onLongClickLabel = stringResource(R.string.trackHeader_more),
        ),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.92f).clip(RoundedCornerShape(Radii.lg)).background(ConcatColors.launchPanel).border(1.dp, ConcatColors.line, RoundedCornerShape(Radii.lg)).auroraFrame(corner = Radii.lg, width = 1.dp, glow = false, strength = 0.7f)) {
            if (card.thumbnail != null) {
                Image(card.thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier.fillMaxSize().background(ConcatColors.launchRaised),
                    contentAlignment = Alignment.Center,
                ) { ConcatIcon(ConcatIcons.Film, tint = Color.White.copy(alpha = 0.5f), size = 24.dp) }
            }
            card.duration?.let {
                Text(
                    secondsLabel(it),
                    style = ConcatType.badge.copy(fontFeatureSettings = "tnum"),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(Spacing.sm)
                        .clip(RoundedCornerShape(Radii.xs)).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
            Text(
                "${project.width}x${project.height}",
                style = ConcatType.badge,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopStart).padding(Spacing.sm)
                    .clip(RoundedCornerShape(Radii.xs)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 5.dp, vertical = 2.dp),
            )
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
        Spacer(Modifier.height(6.dp))
        Text(project.name, style = ConcatType.label.copy(fontSize = ConcatType.body.fontSize), color = ConcatColors.fg, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp))
        Text(openedLabel(project.openedAt), style = ConcatType.caption, color = ConcatColors.fgDim, modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp))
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
