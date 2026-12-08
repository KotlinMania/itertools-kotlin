// port-lint: source size_hint.rs
package io.github.kotlinmania.itertools.sizehint

import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.saturatingAdd
import io.github.kotlinmania.rustlang.core.num.saturatingMul
import io.github.kotlinmania.rustlang.core.num.saturatingSub

// Arithmetic on `Iterator.sizeHint()` values.

/**
 * `SizeHint` is the return type of `Iterator.sizeHint()`.
 */
public typealias SizeHint = Pair<Int, Int?>

/**
 * Add `SizeHint` correctly.
 */
public fun add(a: SizeHint, b: SizeHint): SizeHint {
    val min = a.first.saturatingAdd(b.first)
    val max =
        run {
            val matchVal = Pair(a.second, b.second)
            when {
                matchVal.first != null && matchVal.second != null -> {
                    val x = matchVal.first!!
                    val y = matchVal.second!!
                    x.checkedAdd(y)
                }
                else -> null
            }
        }
    return Pair(min, max)
}

/**
 * Add `x` correctly to a `SizeHint`.
 */
public fun addScalar(sh: SizeHint, x: Int): SizeHint {
    var (low, hi) = sh
    low = low.saturatingAdd(x)
    hi = hi.andThen({ elt -> elt.checkedAdd(x) })
    return Pair(low, hi)
}

/**
 * Subtract `x` correctly from a `SizeHint`.
 */
public fun subScalar(sh: SizeHint, x: Int): SizeHint {
    var (low, hi) = sh
    low = low.saturatingSub(x)
    hi = hi.map({ elt -> elt.saturatingSub(x) })
    return Pair(low, hi)
}

/**
 * Multiply `SizeHint` correctly
 */
public fun mul(a: SizeHint, b: SizeHint): SizeHint {
    val low = a.first.saturatingMul(b.first)
    val hi =
        run {
            val matchVal = Pair(a.second, b.second)
            when {
                matchVal.first != null && matchVal.second != null -> {
                    val x = matchVal.first!!
                    val y = matchVal.second!!
                    x.checkedMul(y)
                }
                matchVal.first != null && matchVal.first == 0 && matchVal.second == null -> 0
                matchVal.first == null && matchVal.second != null && matchVal.second == 0 -> 0
                else -> null
            }
        }
    return Pair(low, hi)
}

/**
 * Multiply `x` correctly with a `SizeHint`.
 */
public fun mulScalar(sh: SizeHint, x: Int): SizeHint {
    var (low, hi) = sh
    low = low.saturatingMul(x)
    hi = hi.andThen({ elt -> elt.checkedMul(x) })
    return Pair(low, hi)
}

/**
 * Return the maximum
 */
public fun max(a: SizeHint, b: SizeHint): SizeHint {
    val (aLower, aUpper) = a
    val (bLower, bUpper) = b
    val lower = io.github.kotlinmania.rustlang.core.cmp.max(aLower, bLower)
    val upper =
        run {
            val matchVal = Pair(aUpper, bUpper)
            when {
                matchVal.first != null && matchVal.second != null -> {
                    val x = matchVal.first!!
                    val y = matchVal.second!!
                    io.github.kotlinmania.rustlang.core.cmp.max(x, y)
                }
                else -> null
            }
        }
    return Pair(lower, upper)
}

/**
 * Return the minimum
 */
public fun min(a: SizeHint, b: SizeHint): SizeHint {
    val (aLower, aUpper) = a
    val (bLower, bUpper) = b
    val lower = io.github.kotlinmania.rustlang.core.cmp.min(aLower, bLower)
    val upper =
        run {
            val matchVal = Pair(aUpper, bUpper)
            when {
                matchVal.first != null && matchVal.second != null -> {
                    val u1 = matchVal.first!!
                    val u2 = matchVal.second!!
                    io.github.kotlinmania.rustlang.core.cmp.min(u1, u2)
                }
                else -> aUpper.or(bUpper)
            }
        }
    return Pair(lower, upper)
}
