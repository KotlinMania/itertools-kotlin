// port-lint: source peek_nth.rs
package io.github.kotlinmania.itertools.peeknth

import io.github.kotlinmania.itertools.peekingtakewhile.PeekingNext
import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.num.saturatingSub
import io.github.kotlinmania.rustlang.core.slice.getMut
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * See [peekNth] for more information.
 */
public open class PeekNth<I, Item> internal constructor(
    iterCtorArg: Fuse<I>,
    bufCtorArg: VecDeque<Item, Global>,
) : PeekingNext, Iterable<Item> where I : Iterator<Item> {
    public var iter: Fuse<I> = iterCtorArg
        internal set

    public var buf: VecDeque<Item, Global> = bufCtorArg
        internal set

    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@PeekNth.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): PeekNth<I, Item> = PeekNth(iter, buf)

    /**
     * Works exactly like the `peek` method in [std.iter.Peekable].
     */
    public open fun peek(): Item? = this.peekNth(0)

    /**
     * Works exactly like the `peekMut` method in [std.iter.Peekable].
     */
    public open fun peekMut(): Item? = this.peekNthMut(0)

    /**
     * Returns a reference to the `nth` value without advancing the iterator.
     *
     * # Examples
     *
     * Basic usage:
     *
     * ```kotlin
     * import itertools.peekNth
     *
     * val xs = Vec.from(listOf(1, 2, 3))
     * var iter = peekNth(ArrayDeque(xs.asSlice()))
     * check(iter.peekNth(0) == 1)
     * check(iter.next() == 1)
     * // The iterator does not advance even if we call `peekNth` multiple times
     * check(iter.peekNth(0) == 2)
     * check(iter.peekNth(1) == 3)
     * check(iter.next() == 2)
     * // Calling `peekNth` past the end of the iterator will return `None`
     * check(iter.peekNth(1) == null)
     * ```
     */
    public open fun peekNth(n: Int): Item? {
        val unbufferedItems = (n + 1).saturatingSub(this.buf.len())
        this.buf.extend(this.iter.byRef().take(unbufferedItems))
        return this.buf.get(n)
    }

    /**
     * Returns a mutable reference to the `nth` value without advancing the iterator.
     *
     * # Examples
     *
     * Basic usage:
     *
     * ```kotlin
     * import itertools.peekNth
     *
     * val xs = Vec.from(listOf(1, 2, 3, 4, 5))
     * var iter = peekNth(ArrayDeque(xs.asSlice()))
     * check(iter.peekNthMut(0) == RustMutableReference(allocateNativeCell(1, PrimitiveLayouts.I32), PrimitiveLayouts.I32))
     * check(iter.next() == 1)
     * // The iterator does not advance even if we call `peekNthMut` multiple times
     * check(iter.peekNthMut(0) == RustMutableReference(allocateNativeCell(2, PrimitiveLayouts.I32), PrimitiveLayouts.I32))
     * check(iter.peekNthMut(1) == RustMutableReference(allocateNativeCell(3, PrimitiveLayouts.I32), PrimitiveLayouts.I32))
     * check(iter.next() == 2)
     * // Peek into the iterator and set the value behind the mutable reference.
     * when (val matchVal = iter.peekNthMut(1)) {
     *     null -> {}
     *     else -> {
     *         val p = matchVal
     *         check(p == 4)
     *         p = 9
     *     }
     * }
     * // The value we put in reappears as the iterator continues.
     * check(iter.next() == 3)
     * check(iter.next() == 9)
     * // Calling `peekNthMut` past the end of the iterator will return `None`
     * check(iter.peekNthMut(1) == null)
     * ```
     */
    public open fun peekNthMut(n: Int): Item? {
        val unbufferedItems = (n + 1).saturatingSub(this.buf.len())
        this.buf.extend(this.iter.byRef().take(unbufferedItems))
        return this.buf.getMut(n)
    }

    /**
     * Works exactly like the `nextIf` method in [std.iter.Peekable].
     */
    public open fun nextIf(func: (Item) -> Boolean): Item? =
        run {
            val matchVal = this.next()
            when {
                matchVal != null && func(matchVal) -> {
                    val item = matchVal
                    item
                }
                matchVal != null -> {
                    val item1 = matchVal
                    this.buf.pushFront(item1)
                    null
                }
                else -> null
            }
        }

    /**
     * Works exactly like the `nextIfEq` method in [std.iter.Peekable].
     */
    public open fun <T> nextIfEq(expected: T): Item? = this.nextIf({ next -> next == expected })

    public open fun next(): Item? = (this.buf.popFront() ?: this.iter.next())

    public open fun sizeHint(): Pair<Int, Int?> = addScalar(this.iter.sizeHint(), this.buf.len())

    public open fun <B> fold(init: B, f: (B, Item) -> B): B {
        var init1 = init
        init1 = this.buf.intoIter().fold(init1, f)
        return this.iter.fold(init1, f)
    }

    public override fun peekingNext(accept: (Item) -> Boolean): Item? {
        (this.peek().filter({ item -> accept(item) }) ?: return null)
        return this.next()
    }

    public companion object {
        public operator fun <I, Item> invoke(
            iter: Fuse<I>,
            buf: VecDeque<Item, Global>,
        ): PeekNth<I, Item> where I : Iterator<Item> = PeekNth<I, Item>(
            iterCtorArg = iter,
            bufCtorArg = buf,
        )
    }
}

/**
 * A drop-in replacement for [std.iter.Peekable] which adds a `peekNth`
 * method allowing the user to `peek` at a value several iterations forward
 * without advancing the base iterator.
 *
 * This differs from `multipeek` in that subsequent calls to `peek` or
 * `peekNth` will always return the same value until `next` is called
 * (making `resetPeek` unnecessary).
 */
public fun <I> peekNth(iterable: I): PeekNth<IntoIter, Item> = PeekNth(iter = iterable.iterator().fuse(), buf = VecDeque.new())
