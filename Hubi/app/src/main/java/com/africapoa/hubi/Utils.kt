package com.africapoa.hubi

import kotlin.math.roundToInt

fun MutableMap<*, *>.asFloat(key: String): Float {
    return (this[key] as? Double)?.toFloat() ?: 0F
}
fun MutableMap<*, *>.asLong(key: String): Long {
    return (this[key] as? Double)?.toLong() ?: 0L
}
fun MutableMap<*, *>.asInt(key: String): Int {
    return (this[key] as? Double)?.toInt() ?: 0
}

fun Int.toCash(): String = "%,d".format(this)
fun Long.toCash(): String = "%,d".format(this)
fun Float.toCash(): String = "%,d".format(this.toInt())
fun Double.toCash(): String = "%,d".format(this.toLong())

fun Number.asQuantity(): Number {
    val num=this.toDouble()
    return if (num  % 1 != 0.0) {
        // Has a fractional part → round to one decimal place
        ((num * 10).roundToInt()) / 10f
    } else {
        // No fractional part → truncate to Int
        num.toInt()
    }
}