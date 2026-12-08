// port-lint: source put_back_n_impl.rs
package io.github.kotlinmania.itertools.putbacknimpl

import io.github.kotlinmania.itertools.combinations.len
import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.new
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * An iterator adaptor that allows putting multiple
 * items in front of the iterator.
 *
 * Iterator element type is `I.Item`.
 */
public open class PutBackN<I : Iterator<Item>, Item> internal constructor(
    topCtorArg: Vec<Item, Global>,
    public var iter: I,
) : Iterable<Item> {
    public var top: Vec<Item, Global> = topCtorArg
        internal set

    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@PutBackN.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): PutBackN<I, Item> = PutBackN(top, iter)

    /**
     * Puts `x` in front of the iterator.
     *
     * The values are yielded in order of the most recently put back
     * values first.
     *
     * ```kotlin
     * import itertools.equal
     * import itertools.putBackN
     *
     * var it = putBackN(1 until 5)
     * it.next()
     * it.putBack(1)
     * it.putBack(0)
     * check(equal(it, 0 until 5))
     * ```
     */
    public open fun putBack(x: Item) {
        this.top.push(x)
    }

    public open fun next(): Item? = (this.top.pop() ?: if (this.iter.hasNext()) this.iter.next() else null)

    public open fun sizeHint(): Pair<Int, Int?> = addScalar(Pair(0, null), this.top.len())

    public open fun <B> fold(init: B, f: (B, Item) -> B): B {
        var init1 = init
        init1 = ArrayDeque(this.top.asSlice()).asReversed().fold(init1, f)
        return this.iter.fold(init1, f)
    }

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            top: Vec<Item, Global>,
            iter: I,
        ): PutBackN<I, Item> = PutBackN<I, Item>(
            topCtorArg = top,
            iter = iter,
        )
    }
}

/**
 * Create an iterator where you can put back multiple values to the front
 * of the iteration.
 *
 * Iterator element type is `I.Item`.
 */
public fun <I> putBackN(iterable: I): PutBackN<IntoIter, Item> = PutBackN(top = Vec.new(), iter = iterable.iterator())
