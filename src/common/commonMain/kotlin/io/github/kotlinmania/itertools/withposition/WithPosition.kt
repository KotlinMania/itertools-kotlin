// port-lint: source with_position.rs
package io.github.kotlinmania.itertools.withposition

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.iter.adapters.peekable.Peekable
import io.github.kotlinmania.rustlang.core.mem.swap
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * An iterator adaptor that wraps each element in an [Position].
 *
 * Iterator element type is `(Position, I.Item)`.
 *
 * See [`withPosition`](Itertools.withPosition) for more information.
 */
public open class WithPosition<I, Item> internal constructor(
    public var handledFirst: Boolean,
    peekableCtorArg: Peekable<Fuse<I>>,
) : Iterable<Pair<Position, Item>> where I : Iterator<Item> {
    public var peekable: Peekable<Fuse<I>> = peekableCtorArg
        internal set

    override fun iterator(): Iterator<Pair<Position, Item>> = object : AbstractIterator<Pair<Position, Item>>() {
        override fun computeNext() {
            when (val v = this@WithPosition.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "WithPosition").field("handled_first", this.handledFirst).field("peekable", this.peekable).finish(); Result.Ok<Unit, Error>(Unit) }

    public open fun clone(): WithPosition<I, Item> = WithPosition(handledFirst = this.handledFirst.clone(), peekable = this.peekable.clone())

    public open fun next(): Pair<Position, Item>? =
        when (val matchVal = this.peekable.next()) {
            // Iterator is finished.
            null -> null
            else -> {
                val item = matchVal
                if (!this.handledFirst) {
                    // Haven't seen the first item yet, and there is one to give.
                    this.handledFirst = true
                    // Peek to see if this is also the last item,
                    // in which case tag it as `Only`.
                    when (this.peekable.peek()) {
                        null -> Pair(Position.Only, item)
                        else -> Pair(Position.First, item)
                    }
                } else {
                    // Have seen the first item, and there's something left.
                    // Peek to see if this is the last item.
                    when (this.peekable.peek()) {
                        null -> Pair(Position.Last, item)
                        else -> Pair(Position.Middle, item)
                    }
                }
            }
        }

    public open fun sizeHint(): Pair<Int, Int?> = this.peekable.sizeHint()

    public open fun <B> fold(init: B, f: (B, Pair<Position, Item>) -> B): B {
        var init1 = init
        when (val matchVal = this.peekable.next()) {
            null -> {}
            else -> {
                var head = matchVal
                if (!this.handledFirst) {
                    // The current head is `First` or `Only`,
                    // it depends if there is another item or not.
                    when (val matchVal1 = this.peekable.next()) {
                        null -> { return f(init1, Pair(Position.Only, head)) }
                        else -> {
                            val second = matchVal1
                            val first = (head).also { head = second }
                            init1 = f(init1, Pair(Position.First, first))
                        }
                    }
                }
                // Have seen the first item, and there's something left.
                init1 = this.peekable.fold(init1, { acc, item ->
                    swap(head, item)
                    f(acc, Pair(Position.Middle, item))
                })
                // The "head" is now the last item.
                init1 = f(init1, Pair(Position.Last, head))
            }
        }
        return init1
    }

    public companion object {
        public operator fun <I, Item> invoke(
            handledFirst: Boolean,
            peekable: Peekable<Fuse<I>>,
        ): WithPosition<I, Item> where I : Iterator<Item> = WithPosition<I, Item>(
            handledFirst = handledFirst,
            peekableCtorArg = peekable,
        )
    }
}

/**
 * Create a new `WithPosition` iterator.
 */
public fun <Item, I> withPosition(iter: I): WithPosition<I, Item> where I : Iterator<Item> = WithPosition(handledFirst = false, peekable = iter.fuse().peekable())

/**
 * The first component of the value yielded by `WithPosition`.
 * Indicates the position of this element in the iterator results.
 *
 * See [`withPosition`](Itertools.withPosition) for more information.
 */
public sealed class Position {
    /**
     * This is the first element.
     */
    public data object First : Position()
    /**
     * This is neither the first nor the last element.
     */
    public data object Middle : Position()
    /**
     * This is the last element.
     */
    public data object Last : Position()
    /**
     * This is the only element.
     */
    public data object Only : Position()

    public fun rustEquals(other: Position): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        First -> 0
        Middle -> 1
        Last -> 2
        Only -> 3
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}
