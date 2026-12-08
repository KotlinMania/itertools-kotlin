// port-lint: tests size_hint.rs
package io.github.kotlinmania.itertools.sizehint

// Arithmetic on `Iterator.sizeHint()` values.

public class SizeHintInlineTests {
    @kotlin.test.Test
    public fun mulSizeHints() {
        check(mul(Pair(3, 4), Pair(3, 4)) == Pair(9, 16))
        check(mul(Pair(3, 4), Pair(Int.MAX_VALUE, null)) == Pair(Int.MAX_VALUE, null))
        check(mul(Pair(3, null), Pair(0, 0)) == Pair(0, 0))
    }
}
