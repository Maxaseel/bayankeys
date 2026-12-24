package com.example.bubble

internal enum class LensChatIndicator { NONE, DOT, PULSE }

internal fun lensChatIndicator(busy: Boolean, unread: Boolean, visible: Boolean, animate: Boolean): LensChatIndicator =
    when {
        visible -> LensChatIndicator.NONE
        busy && animate -> LensChatIndicator.PULSE
        busy || unread -> LensChatIndicator.DOT
        else -> LensChatIndicator.NONE
    }
