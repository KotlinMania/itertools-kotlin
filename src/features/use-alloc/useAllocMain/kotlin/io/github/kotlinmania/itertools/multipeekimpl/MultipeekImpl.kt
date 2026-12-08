// port-lint: source multipeek_impl.rs
package io.github.kotlinmania.itertools.multipeekimpl

import io.github.kotlinmania.itertools.peekingtakewhile.PeekingNext
import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * See [multipeek] for more information.
 */
public open class MultiPeek<I, Item> internal constructor(
    iterCtorArg: Fuse<I>,
    bufCtorArg: VecDeque<Item, Global>,
    public var index: Int,
) : PeekingNext, Iterable<Item> where I : Iterator<Item> {
    public var iter: Fuse<I> = iterCtorArg
        internal set

    public var buf: VecDeque<Item, Global> = bufCtorArg
        internal set

    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@MultiPeek.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): MultiPeek<I, Item> = MultiPeek(iter, buf, index)

    /**
     * Reset the peeking “cursor”
     */
    public open fun resetPeek() {
        this.index = 0
    }

    /**
     * Works exactly like `.next()` with the only difference that it doesn't
     * advance itself. `.peek()` can be called multiple times, to peek
     * further ahead.
     * When `.next()` is called, reset the peeking “cursor”.
     */
    public open fun peek(): Item? {
        val ret =
            if (this.index < this.buf.len()) {
                this.buf[this.index]
            } else {
                when (val matchVal = this.iter.next()) {
                    null -> { return null }
                    else -> {
                        val x = matchVal
                        this.buf.pushBack(x)
                        this.buf[this.index]
                    }
                }
            }
        this.index += 1
        return ret
    }

    public override fun peekingNext(accept: (Item) -> Boolean): Item? {
        if (this.buf.isEmpty()) {
            when (val matchVal = this.peek()) {
                null -> {}
                else -> {
                    val r = matchVal
                    if (!accept(r)) {
                        return null
                    }
                }
            }
        } else when (val matchVal1 = this.buf.front()) {
            null -> {}
            else -> {
                val r1 = matchVal1
                if (!accept(r1)) {
                    return null
                }
            }
        }
        return this.next()
    }

    public open fun next(): Item? {
        this.index = 0
        return (this.buf.popFront() ?: this.iter.next())
    }

    public open fun sizeHint(): Pair<Int, Int?> = addScalar(this.iter.sizeHint(), this.buf.len())

    public open fun <B> fold(init: B, f: (B, Item) -> B): B {
        var init1 = init
        init1 = this.buf.intoIter().fold(init1, f)
        return this.iter.fold(init1, f)
    }

    // Same size

    public companion object {
        public operator fun <I, Item> invoke(
            iter: Fuse<I>,
            buf: VecDeque<Item, Global>,
            index: Int,
        ): MultiPeek<I, Item> where I : Iterator<Item> = MultiPeek<I, Item>(
            iterCtorArg = iter,
            bufCtorArg = buf,
            index = index,
        )
    }
}

/**
 * An iterator adaptor that allows the user to peek at multiple `.next()`
 * values without advancing the base iterator.
 *
 * [IntoIterator] enabled version of [Itertools.multipeek].
 */
public fun <I> multipeek(iterable: I): MultiPeek<IntoIter, Item> = MultiPeek(iter = iterable.iterator().fuse(), buf = VecDeque.new(), index = 0)
