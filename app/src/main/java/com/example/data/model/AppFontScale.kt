package com.example.data.model

const val MIN_APP_FONT_SCALE = 0.85f
const val MAX_APP_FONT_SCALE = 1.30f
const val DEFAULT_APP_FONT_SCALE = 1f

fun normalizeAppFontScale(value: Float): Float =
    if (value.isFinite()) value.coerceIn(MIN_APP_FONT_SCALE, MAX_APP_FONT_SCALE) else DEFAULT_APP_FONT_SCALE
