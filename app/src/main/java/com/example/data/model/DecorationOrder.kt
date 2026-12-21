package com.example.data.model

/** Style IDs are stable; position zero always remains the undecorated option. */
internal fun normalizeDecorationOrder(saved: List<Int>, styleCount: Int): List<Int> {
    val valid = 1 until styleCount
    val known = saved.filter { it in valid }.distinct()
    return known + valid.filterNot { it in known }
}

internal fun moveDecorationStyle(order: List<Int>, styleId: Int, position: Int): List<Int> {
    if (styleId !in order || position !in 1..order.size) return order
    return order.toMutableList().apply {
        remove(styleId)
        add(position - 1, styleId)
    }
}
