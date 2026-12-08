// port-lint: source take_while_inclusive.rs
package io.github.kotlinmania.itertools.takewhileinclusive

import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * An iterator adaptor that consumes elements while the given predicate is
 * `true`, including the element for which the predicate first returned
 * `false`.
 *
 * See [`takeWhileInclusive`](Itertools.takeWhileInclusive)
 * for more information.
 */
public open class TakeWhileInclusive<I, F>(
    public var iter: I,
    public var predicate: F,
    public var done: Boolean,
) {
    public open fun clone(): TakeWhileInclusive<I, F> = TakeWhileInclusive(iter, predicate, done)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "TakeWhileInclusive").field("iter", this.iter).field("done", this.done).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        /**
         * Create a new [TakeWhileInclusive] from an iterator and a predicate.
         */
        public fun <Item, I> new(iter: I, predicate: (Item) -> Boolean): TakeWhileInclusive<I, (Item) -> Boolean> where I : Iterator<Item> = TakeWhileInclusive(iter = iter, predicate = predicate, done = false)
    }
}

public fun <Item, I> (TakeWhileInclusive<I, (Item) -> Boolean>).next(): Item? where I : Iterator<Item> =
    if (this.done) {
        null
    } else {
        (if (this.iter.hasNext()) this.iter.next() else null)?.let({ item ->
            if (!(this.predicate)(item)) {
                this.done = true
            }
            item
        })
    }

public fun <Item, I> (TakeWhileInclusive<I, (Item) -> Boolean>).sizeHint(): Pair<Int, Int?> where I : Iterator<Item> =
    if (this.done) {
        Pair(0, 0)
    } else {
        Pair(0, Pair(0, null).second)
    }

public fun <Item, I, B> (TakeWhileInclusive<I, (Item) -> Boolean>).fold(init: B, f: (B, Item) -> B): B where I : Iterator<Item> =
    if (this.done) {
        init
    } else {
        val predicate = this.predicate
        this.iter.tryFold(init, { accInit, item ->
            var acc = accInit
            val isOk = predicate(item)
            acc = f(acc, item)
            if (isOk) {
                Result.Ok(acc)
            } else {
                Result.Err(acc)
            }
        }, { wArg0: B -> Result.fromOutput<B, Any?>(wArg0) }, { wArg0: Result<Nothing, Any?> -> Result.fromResidual<B, Any?>(wArg0) }).unwrapOrElse({ err -> err })
    }
