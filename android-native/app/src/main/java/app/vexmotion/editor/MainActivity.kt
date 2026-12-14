// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.vexmotion.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import app.vexmotion.editor.ui.theme.VexmotionColors
import app.vexmotion.editor.ui.theme.VexPalettes
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.vexmotion.editor.engine.Wakefulness
import app.vexmotion.editor.ui.EngineFailedScreen
import app.vexmotion.editor.ui.editor.EditorScreen
import app.vexmotion.editor.ui.projects.ProjectsScreen
import app.vexmotion.editor.ui.settings.SettingsScreen
import app.vexmotion.editor.ui.settings.AppLanguage
import app.vexmotion.editor.ui.theme.VexmotionTheme
import kotlinx.coroutines.launch

/** Three screens: the projects, the editor on one of them, and settings. */
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLanguage.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        // The launch splash (Theme.Vexmotion.Starting) hands over to the app's
        // theme here; this must come before super.onCreate.
        installSplashScreen()
        // Light bar icons over the dark theme, whatever the phone's own setting.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        VexmotionColors.palette = VexPalettes.load(this)
        // For a run driven over adb: --es open <project folder> [--es tool captions|speech]
        val opening = intent.getStringExtra("open")
        val openingTool = intent.getStringExtra("tool")
        val failure = vexmotion.engineFailure
        if (failure != null) {
            setContent { VexmotionTheme { EngineFailedScreen(failure) } }
            return
        }
        Smoke.run(vexmotion)
        // The screen stays on while the engine runs a job (#695).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                Wakefulness.held.collect { held ->
                    if (held) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
            }
        }
        setContent {
            VexmotionTheme {
              Box(Modifier.fillMaxSize()) {
                var open by rememberSaveable { mutableStateOf(opening) }
                var tool by rememberSaveable { mutableStateOf(openingTool) }
                // A new editor each time a project opens, even the same one again.
                var session by rememberSaveable { mutableIntStateOf(0) }
                var settings by rememberSaveable { mutableStateOf(false) }
                val path = open
                // Which screen, as one value, so the change between two can be animated:
                // a project opens by growing out of Home and closes by shrinking back into it.
                val screen = Screen(if (path != null) 2 else if (settings) 1 else 0, path)
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        when {
                            targetState.kind == 2 ->
                                (fadeIn(tween(320, delayMillis = 70)) + scaleIn(tween(420, easing = FastOutSlowInEasing), initialScale = 0.9f)) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(tween(300), targetScale = 1.06f))
                            initialState.kind == 2 ->
                                (fadeIn(tween(300, delayMillis = 60)) + scaleIn(tween(380, easing = FastOutSlowInEasing), initialScale = 1.06f)) togetherWith
                                    (fadeOut(tween(160)) + scaleOut(tween(280), targetScale = 0.9f))
                            targetState.kind == 1 ->
                                (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(280))) togetherWith
                                    (slideOutHorizontally(tween(340)) { -it / 5 } + fadeOut(tween(200)))
                            else ->
                                (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it / 5 } + fadeIn(tween(280))) togetherWith
                                    (slideOutHorizontally(tween(340)) { it / 3 } + fadeOut(tween(200)))
                        }
                    },
                    label = "screen",
                ) { shown ->
                    when (shown.kind) {
                        1 -> SettingsScreen(onBack = { settings = false })
                        0 -> ProjectsScreen(
                            onOpen = { project, startTool ->
                                session += 1
                                tool = startTool
                                open = project
                            },
                            onSettings = { settings = true },
                        )
                        else -> EditorScreen(shown.path.orEmpty(), session, onClosed = {
                            open = null
                            tool = null
                        }, startTool = tool)
                    }
                }
              }
            }
        }
    }
}

/** One of the app's three screens (0 Home, 1 Settings, 2 the editor, with its project's folder). */
private data class Screen(val kind: Int, val path: String?)
