package com.example.data.local

data class ClipboardPrivacy(
    val retentionMinutes: Int = 0,
    val excludedEditors: Set<String> = emptySet()
)
