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
import com.vex.motion.ui.VideoEditorScreen
import android.net.Uri

/** Satu-satunya Activity: Beranda -> New Project -> Editor. Tidak ada login atau akun. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VexTheme { AppRoot() } }
    }
}

private data class Nav(val creating: Boolean = false, val source: ImageSource? = null, val videoUri: Uri? = null)

@Composable
private fun AppRoot() {
    var nav by remember { mutableStateOf(Nav()) }
    AnimatedContent(
        targetState = nav,
        transitionSpec = {
            if (targetState.source != null || targetState.videoUri != null) {   // BUKA editor
                (fadeIn(tween(380)) + scaleIn(tween(380), initialScale = 0.92f)) togetherWith fadeOut(tween(220))
            } else if (initialState.source != null || initialState.videoUri != null) {   // TUTUP editor
                fadeIn(tween(320)) togetherWith (fadeOut(tween(260)) + scaleOut(tween(260), targetScale = 1.06f))
            } else {
                fadeIn(tween(260)) togetherWith fadeOut(tween(200))
            }
        },
        label = "root"
    ) { n ->
        val s = n.source
        val v = n.videoUri
        if (v != null) {
            BackHandler { nav = Nav() }
            VideoEditorScreen(uri = v, onBack = { nav = Nav() })
        } else if (s != null) {
            BackHandler { nav = Nav() }
            EditorScreen(initial = s, onBack = { nav = Nav() })
        } else if (n.creating) {
            BackHandler { nav = Nav() }
            NewProjectScreen(onBack = { nav = Nav() }, onCreate = { nav = Nav(source = it) })
        } else {
            HomeScreen(onPick = { nav = Nav(source = it) }, onNew = { nav = Nav(creating = true) }, onPickVideo = { nav = Nav(videoUri = it) })
        }
    }
}
