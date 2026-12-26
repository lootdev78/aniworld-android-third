package io.github.emanschi.aniworldandroid.shortcut

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.widget.Toast
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.emanschi.aniworldandroid.MainActivity
import io.github.emanschi.aniworldandroid.R
import io.github.emanschi.aniworldandroid.core.SeriesSummary

object AnimeShortcut {
    suspend fun pin(context: Context, series: SeriesSummary) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Toast.makeText(context, R.string.shortcut_unsupported, Toast.LENGTH_LONG).show()
            return
        }
        if (!series.slug.matches(Regex("[a-z0-9][a-z0-9._-]{0,159}"))) {
            Toast.makeText(context, R.string.shortcut_invalid_anime, Toast.LENGTH_LONG).show()
            return
        }
        val manager = context.getSystemService(ShortcutManager::class.java)
        if (manager == null || !manager.isRequestPinShortcutSupported) {
            Toast.makeText(context, R.string.shortcut_unsupported, Toast.LENGTH_LONG).show()
            return
        }

        val deepLink = Uri.Builder()
            .scheme("aniworldapp")
            .authority("anime")
            .appendPath(series.slug)
            .build()
        val intent = Intent(Intent.ACTION_VIEW, deepLink, context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val icon = loadCover(context, series)?.let(Icon::createWithBitmap)
            ?: Icon.createWithResource(context, R.mipmap.ic_launcher)
        val shortcut = ShortcutInfo.Builder(context, "anime-${series.slug}")
            .setShortLabel(series.title.ifBlank { series.slug })
            .setLongLabel(series.title.ifBlank { series.slug })
            .setIcon(icon)
            .setIntent(intent)
            .build()

        val result = runCatching {
            manager.requestPinShortcut(shortcut, null)
            true
        }.getOrDefault(false)
        Toast.makeText(
            context,
            if (result) R.string.shortcut_requested else R.string.shortcut_unsupported,
            Toast.LENGTH_LONG,
        ).show()
    }

    private suspend fun loadCover(context: Context, series: SeriesSummary): android.graphics.Bitmap? {
        val url = series.coverUrl?.takeUnless { SeriesSummary.isLegacyCover(it) } ?: return null
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(192, 192)
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
        return runCatching { result.image.toBitmap(192, 192) }.getOrNull()
    }
}
