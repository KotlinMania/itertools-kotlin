package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.num.checkedAdd

// Licensed under the Apache License, Version 2.0
// <https://www.apache.org/licenses/LICENSE-2.0> or the MIT license
// <https://opensource.org/licenses/MIT>, at your
// option. This file may not be copied, modified, or distributed
// except according to those terms.

public class AdaptorsInlineTests {
    @kotlin.test.Test
    public fun testCheckedBinomial() {
        // With the first row: [1, 0, 0, ...] and the first column full of 1s, we check
        // row by row the recurrence relation of binomials (which is an equivalent definition).
        // For n >= 1 and k >= 1 we have:
        // binomial(n, k) == binomial(n - 1, k - 1) + binomial(n - 1, k)
        val LIMIT: Int = 500
        var row = Vec.fromElem(0, LIMIT + 1)
        row.set(0, 1)
        for (n in 0..LIMIT) {
            for (k in 0..LIMIT) {
                check(row.get(k) == checkedBinomial(n, k))
            }
            row = Vec.from(listOf(1).chain((1..LIMIT).map(closure@{ k1 -> ((row.get(k1 - 1) ?: return@closure null)).checkedAdd((row.get(k1) ?: return@closure null)) })).toList())
        }
    }
}
