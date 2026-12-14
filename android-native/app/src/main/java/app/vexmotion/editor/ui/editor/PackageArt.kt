package app.vexmotion.editor.ui.editor

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/*
 * The pictures that stand for catalogue packages. Each package has an icon of
 * its own, `pkg_<id>` in drawable-nodpi (made by android-native/scripts/
 * make_package_icons.py); they are found by name because the catalogue is data
 * the engine reports, not something the app lists.
 */

/** The drawable that is one package's own icon, or 0 when the build has none for [id]. */
fun packageIconRes(context: Context, id: String): Int {
    val slug = id.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
    return context.resources.getIdentifier("pkg_$slug", "drawable", context.packageName)
}

/** [packageIconRes] for the package [id], looked up once while it stays the same. */
@Composable
fun rememberPackageIcon(id: String): Int {
    val context = LocalContext.current
    return remember(id) { packageIconRes(context, id) }
}
