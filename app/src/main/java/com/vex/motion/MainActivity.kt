package com.vex.motion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.vex.motion.ui.EditorScreen
import com.vex.motion.ui.HomeScreen
import com.vex.motion.ui.ImageSource
import com.vex.motion.ui.NewProjectScreen
import com.vex.motion.ui.VexTheme

/** Satu-satunya Activity: Beranda -> New Project -> Editor. Tidak ada login atau akun. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VexTheme { AppRoot() } }
    }
}

private sealed interface Route {
    data object Home : Route
    data object NewProject : Route
    data class Editor(val src: ImageSource) : Route
}

@Composable
private fun AppRoot() {
    var route by remember { mutableStateOf<Route>(Route.Home) }
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            if (targetState is Route.Editor) {   // BUKA editor: membesar sambil muncul
                (fadeIn(tween(380)) + scaleIn(tween(380), initialScale = 0.92f)) togetherWith fadeOut(tween(220))
            } else if (initialState is Route.Editor) {   // TUTUP editor
                fadeIn(tween(320)) togetherWith (fadeOut(tween(260)) + scaleOut(tween(260), targetScale = 1.06f))
            } else {
                fadeIn(tween(240)) togetherWith fadeOut(tween(200))
            }
        },
        label = "root"
    ) { r ->
        when (r) {
            is Route.Home -> HomeScreen(onNew = { route = Route.NewProject }, onOpen = { route = Route.Editor(it) })
            is Route.NewProject -> {
                BackHandler { route = Route.Home }
                NewProjectScreen(onBack = { route = Route.Home }, onCreate = { route = Route.Editor(it) })
            }
            is Route.Editor -> {
                BackHandler { route = Route.Home }
                EditorScreen(initial = r.src, onBack = { route = Route.Home })
            }
        }
    }
}
