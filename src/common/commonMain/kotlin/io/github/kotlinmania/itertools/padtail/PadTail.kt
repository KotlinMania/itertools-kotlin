// port-lint: source pad_tail.rs
package io.github.kotlinmania.itertools.padtail

import io.github.kotlinmania.itertools.sizehint.max
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.num.saturatingSub
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * An iterator adaptor that pads a sequence to a minimum length by filling
 * missing elements using a closure.
 *
 * Iterator element type is `I.Item`.
 *
 * See [`padUsing`](Itertools.padUsing) for more information.
 */
public open class PadUsing<I, F>(
    public var iter: Fuse<I>,
    public var min: Int,
    public var pos: Int,
    public var filler: F,
) {
    public open fun clone(): PadUsing<I, F> = PadUsing(iter, min, pos, filler)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "PadUsing").field("iter", this.iter).field("min", this.min).field("pos", this.pos).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

/**
 * Create a new `PadUsing` iterator.
 */
public fun <Item, I> padUsing(iter: I, min: Int, filler: (Int) -> Item): PadUsing<I, (Int) -> Item> where I : Iterator<Item> = PadUsing(iter = iter.fuse(), min = min, pos = 0, filler = filler)

public fun <Item, I> (PadUsing<I, (Int) -> Item>).next(): Item? where I : Iterator<Item> =
    when (val matchVal = this.iter.next()) {
        null -> {
            if (this.pos < this.min) {
                val e: Item? = (this.filler)(this.pos)
                this.pos += 1
                e
            } else {
                null
            }
        }
        else -> {
            val e1 = matchVal
            this.pos += 1
            e1
        }
    }

public fun <Item, I> (PadUsing<I, (Int) -> Item>).sizeHint(): Pair<Int, Int?> where I : Iterator<Item> {
    val tail = this.min.saturatingSub(this.pos)
    return max(this.iter.sizeHint(), Pair(tail, tail))
}

public fun <Item, I, B> (PadUsing<I, (Int) -> Item>).fold(init: B, f: (B, Item) -> B): B where I : Iterator<Item> {
    var init1 = init
    var pos = this.pos
    init1 = this.iter.fold(init1, { acc, item ->
        pos += 1
        f(acc, item)
    })
    return (pos until this.min).map(this.filler).fold(init1, f)
}

public fun <Item, I> (PadUsing<I, (Int) -> Item>).nextBack(): Item? where I : Iterator<Item> =
    if (this.min == 0) {
        this.iter.nextBack()
    } else if (this.iter.len() >= this.min) {
        this.min -= 1
        this.iter.nextBack()
    } else {
        this.min -= 1
        (this.filler)(this.min)
    }

public fun <Item, I, B> (PadUsing<I, (Int) -> Item>).rfold(init: B, f: (B, Item) -> B): B where I : Iterator<Item> {
    var init1 = init
    init1 = (this.iter.len() until this.min).map(this.filler).rfold(init1, f)
    return this.iter.rfold(init1, f)
}
