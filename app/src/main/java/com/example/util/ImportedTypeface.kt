package com.example.util

import android.graphics.Typeface
import android.os.Build
import java.io.File

/** Loads the font immediately so callers can handle rejection before rendering any text. */
internal fun loadImportedTypeface(file: File): Typeface {
    require(file.isFile)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        requireNotNull(Typeface.Builder(file).build()) { "Invalid font" }
    } else {
        Typeface.createFromFile(file)
    }
}
