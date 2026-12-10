package com.pass.hype.components

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(val name: String, val packageName: String)

/** The apps in the phone's launcher: their names and icons. */
object InstalledApps {
    private const val ICON_PX = 144

    @Volatile
    private var cache: List<InstalledApp>? = null
    private val icons = LruCache<String, ImageBitmap>(100)

    /** @param refresh re-read the list, to pick up newly installed apps */
    suspend fun load(context: Context, refresh: Boolean = false): List<InstalledApp> =
        cache.takeUnless { refresh } ?: withContext(Dispatchers.IO) {
            runCatching {
                context.getSystemService(LauncherApps::class.java)
                    .getActivityList(null, Process.myUserHandle())
                    .map { InstalledApp(it.label.toString(), it.applicationInfo.packageName) }
                    .filter { it.packageName != context.packageName }
                    .distinctBy { it.packageName }
                    .sortedBy { it.name.lowercase() }
            }.getOrDefault(emptyList()).also { cache = it }
        }

    /** The installed app with this package, re-reading the list if it's new. */
    suspend fun find(context: Context, packageName: String): InstalledApp? =
        load(context).firstOrNull { it.packageName == packageName }
            ?: load(context, refresh = true).firstOrNull { it.packageName == packageName }

    /**
     * The icon of the app with [packageName], or else of the app called [name].
     * Null if neither is installed.
     */
    suspend fun icon(context: Context, name: String, packageName: String? = null): ImageBitmap? {
        val apps = load(context)
        val app = apps.firstOrNull { it.packageName == packageName }
            ?: apps.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
            ?: return null
        return icons.get(app.packageName) ?: withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(app.packageName)
                    .toCircleBitmap()
                    .asImageBitmap()
            }.getOrNull()?.also { icons.put(app.packageName, it) }
        }
    }

    /**
     * A square bitmap meant to be clipped to a circle. The system draws icons already masked to
     * the phone's icon shape, which a circle would cut a second time, so:
     * - adaptive icons are drawn from their own layers, filling the whole square (a layer is
     *   108 units wide and the middle 72 are the visible part);
     * - older, pre-shaped icons sit smaller on a white disc.
     */
    private fun Drawable.toCircleBitmap(): Bitmap {
        val bitmap = createBitmap(ICON_PX, ICON_PX)
        val canvas = Canvas(bitmap)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is AdaptiveIconDrawable) {
            val overflow = ICON_PX / 4
            listOfNotNull(background, foreground).forEach {
                it.setBounds(-overflow, -overflow, ICON_PX + overflow, ICON_PX + overflow)
                it.draw(canvas)
            }
        } else {
            canvas.drawColor(android.graphics.Color.WHITE)
            val inset = ICON_PX / 7
            setBounds(inset, inset, ICON_PX - inset, ICON_PX - inset)
            draw(canvas)
        }
        return bitmap
    }
}

/** The installed app's icon when [appName] matches one, otherwise its first letter. */
@Composable
fun AppIcon(appName: String, size: Dp, modifier: Modifier = Modifier, packageName: String? = null) {
    val context = LocalContext.current.applicationContext
    val icon by produceState<ImageBitmap?>(initialValue = null, appName, packageName) {
        value = InstalledApps.icon(context, appName, packageName)
    }
    val bitmap = icon

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = if (bitmap == null) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(bitmap, contentDescription = null, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    appName.trim().take(1).uppercase().ifEmpty { "?" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
