// port-lint: source size_hint.rs
package io.github.kotlinmania.itertools

import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.saturatingAdd
import io.github.kotlinmania.rustlang.core.num.saturatingMul
import io.github.kotlinmania.rustlang.core.num.saturatingSub
import kotlin.math.max as cmpMax
import kotlin.math.min as cmpMin

/**
 * `SizeHint` is the return type of `Iterator.sizeHint()`.
 */
data class SizeHint(
    val lower: Int,
    val upper: Int?,
)

private fun Int.usizeSaturatingSub(other: Int): Int {
    if (other <= 0) return this
    if (this <= 0) return 0
    return this.toUInt().saturatingSub(other.toUInt()).toInt()
}

/** Add `SizeHint` correctly. */
fun add(a: SizeHint, b: SizeHint): SizeHint {
    val min = a.lower.saturatingAdd(b.lower)
    val max =
        if (a.upper != null && b.upper != null) {
            val x = a.upper
            val y = b.upper
            x.checkedAdd(y)
        } else {
            null
        }

    return SizeHint(min, max)
}

/** Add `x` correctly to a `SizeHint`. */
fun addScalar(sh: SizeHint, x: Int): SizeHint {
    var (low, hi) = sh
    low = low.saturatingAdd(x)
    hi = hi?.let { elt -> elt.checkedAdd(x) }
    return SizeHint(low, hi)
}

/** Subtract `x` correctly from a `SizeHint`. */
fun subScalar(sh: SizeHint, x: Int): SizeHint {
    var (low, hi) = sh
    low = low.usizeSaturatingSub(x)
    hi = hi?.let { elt -> elt.usizeSaturatingSub(x) }
    return SizeHint(low, hi)
}

/** Multiply `SizeHint` correctly */
fun mul(a: SizeHint, b: SizeHint): SizeHint {
    val low = a.lower.saturatingMul(b.lower)
    val hi =
        if (a.upper != null && b.upper != null) {
            val x = a.upper
            val y = b.upper
            x.checkedMul(y)
        } else if ((a.upper == 0 && b.upper == null) || (a.upper == null && b.upper == 0)) {
            0
        } else {
            null
        }
    return SizeHint(low, hi)
}

/** Multiply `x` correctly with a `SizeHint`. */
fun mulScalar(sh: SizeHint, x: Int): SizeHint {
    var (low, hi) = sh
    low = low.saturatingMul(x)
    hi = hi?.let { elt -> elt.checkedMul(x) }
    return SizeHint(low, hi)
}

/** Return the maximum */
fun max(a: SizeHint, b: SizeHint): SizeHint {
    val (aLower, aUpper) = a
    val (bLower, bUpper) = b

    val lower = cmpMax(aLower, bLower)

    val upper =
        if (aUpper != null && bUpper != null) {
            cmpMax(aUpper, bUpper)
        } else {
            null
        }

    return SizeHint(lower, upper)
}

/** Return the minimum */
fun min(a: SizeHint, b: SizeHint): SizeHint {
    val (aLower, aUpper) = a
    val (bLower, bUpper) = b
    val lower = cmpMin(aLower, bLower)
    val upper =
        if (aUpper != null && bUpper != null) {
            val u1 = aUpper
            val u2 = bUpper
            cmpMin(u1, u2)
        } else {
            aUpper ?: bUpper
        }
    return SizeHint(lower, upper)
}
