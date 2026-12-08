// port-lint: source iter_index.rs
package io.github.kotlinmania.itertools.iterindex

import io.github.kotlinmania.rustlang.core.iter.adapters.skip.Skip
import io.github.kotlinmania.rustlang.core.iter.adapters.take.Take
import io.github.kotlinmania.rustlang.core.num.saturatingSub
import io.github.kotlinmania.rustlang.core.ops.range.Range
import io.github.kotlinmania.rustlang.core.ops.range.RangeFrom
import io.github.kotlinmania.rustlang.core.ops.range.RangeFull
import io.github.kotlinmania.rustlang.core.ops.range.RangeInclusive
import io.github.kotlinmania.rustlang.core.ops.range.RangeTo
import io.github.kotlinmania.rustlang.core.ops.range.RangeToInclusive

public interface Sealed

/**
 * Used by [Itertools.get] to know which iterator
 * to turn different ranges into.
 */
public interface IteratorIndex<I, Item, out Output> : Sealed {
    /**
     * Returns an adapted iterator for the current index.
     *
     * Prefer calling [Itertools.get] instead
     * of calling this directly.
     */
    public fun index(from: I): Output
}

public fun <Item, I> Range<Int>.index(iter: I): Skip<Take<I>> where I : Iterator<Item> = iter.take(this.end).skip(this.start)

public fun <Item, I> RangeInclusive<Int>.index(iter: I): Take<Skip<I>> where I : Iterator<Item> {
    // end - start + 1 without overflowing if possible
    val length =
        if (this.end() == Int.MAX_VALUE) {
            check(this.start() != 0)
            this.end() - this.start() + 1
        } else {
            (this.end() + 1).saturatingSub(this.start())
        }
    return iter.skip(this.start()).take(length)
}

public fun <Item, I> RangeTo<Int>.index(iter: I): Take<I> where I : Iterator<Item> = iter.take(this.end)

public fun <Item, I> RangeToInclusive<Int>.index(iter: I): Take<I> where I : Iterator<Item> {
    check(this.end != Int.MAX_VALUE)
    return iter.take(this.end + 1)
}

public fun <Item, I> RangeFrom<Int>.index(iter: I): Skip<I> where I : Iterator<Item> = iter.skip(this.start)

public fun <Item, I> RangeFull.index(iter: I): I where I : Iterator<Item> = iter

public fun <Output, I, R> get(iter: I, index: R): Output where R : IteratorIndex<IntoIter, Output>, Output : Iterable<Item> = index.index(iter.iterator())
