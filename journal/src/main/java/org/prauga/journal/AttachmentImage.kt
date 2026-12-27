// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val cache = LruCache<String, ImageBitmap>(48)

private sealed interface Decoded {
    data object Pending : Decoded

    data object Unavailable : Decoded

    data class Ready(val image: ImageBitmap) : Decoded
}

private fun decode(file: File, maxPx: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
    return BitmapFactory.decodeFile(
            file.path,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )
        ?.asImageBitmap()
}

/** A photo from [file], or a labelled placeholder when the file is missing or can't be decoded. */
@Composable
internal fun AttachmentImage(
    file: File?,
    contentDescription: String,
    maxPx: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val key = file?.let { "${it.path}@$maxPx" }
    val decoded by
        produceState(key?.let(cache::get)?.let(Decoded::Ready) ?: Decoded.Pending, key) {
            if (value is Decoded.Ready) return@produceState
            if (file == null || key == null) {
                value = Decoded.Unavailable
                return@produceState
            }
            val image = withContext(Dispatchers.IO) { decode(file, maxPx) }
            if (image != null) cache.put(key, image)
            value = image?.let(Decoded::Ready) ?: Decoded.Unavailable
        }
    when (val current = decoded) {
        is Decoded.Ready ->
            Image(current.image, contentDescription, modifier, contentScale = contentScale)
        Decoded.Pending -> Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
        Decoded.Unavailable -> {
            val label = stringResource(R.string.photo_unavailable_description, contentDescription)
            Box(
                modifier.background(MaterialTheme.colorScheme.surfaceVariant).semantics {
                    this.contentDescription = label
                },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.photo_unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(PvotSpacing.XS).clearAndSetSemantics {},
                )
            }
        }
    }
}
