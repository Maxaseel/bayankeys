package com.example.ime

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import coil.compose.AsyncImage
import com.example.data.model.KeyboardImageFit
import com.example.data.model.KeyboardImageOptions
import kotlin.math.max
import kotlin.math.min

internal fun keyboardImageScale(options: KeyboardImageOptions): ContentScale {
    val image = options.normalized()
    return object : ContentScale {
        override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
            if (srcSize.width <= 0f || srcSize.height <= 0f) return ScaleFactor(1f, 1f)
            val width = dstSize.width / srcSize.width
            val height = dstSize.height / srcSize.height
            val scale = (if (image.fit == KeyboardImageFit.CROP) max(width, height) else min(width, height)) * image.zoom
            return ScaleFactor(scale, scale)
        }
    }
}

/** Both the editor and the keyboard use the same crop and physical alignment. */
@Composable
internal fun KeyboardBackgroundImage(
    uri: String,
    options: KeyboardImageOptions,
    modifier: Modifier = Modifier,
    onImageSize: (Int, Int) -> Unit = { _, _ -> }
) {
    val image = options.normalized()
    val scale = remember(image.fit, image.zoom) { keyboardImageScale(image) }
    Box(modifier.clipToBounds()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            AsyncImage(
                model = uri,
                contentDescription = null,
                onSuccess = { state ->
                    val drawable = state.result.drawable
                    if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                        onImageSize(drawable.intrinsicWidth, drawable.intrinsicHeight)
                    }
                },
                contentScale = scale,
                alignment = BiasAlignment(image.offsetX, image.offsetY),
                modifier = Modifier.fillMaxSize().alpha(image.opacity)
            )
        }
    }
}
