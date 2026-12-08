// port-lint: source peeking_take_while.rs
package io.github.kotlinmania.itertools.peekingtakewhile

import io.github.kotlinmania.itertools.adaptors.PutBack
import io.github.kotlinmania.itertools.adaptors.putBack
import io.github.kotlinmania.itertools.repeatn.RepeatN
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.ffi.cstr.Bytes
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.iter.adapters.peekable.Peekable
import io.github.kotlinmania.rustlang.core.iter.adapters.rev.Rev
import io.github.kotlinmania.rustlang.core.iter.sources.empty.Empty
import io.github.kotlinmania.rustlang.core.result.Iter
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.str.CharIndices
import io.github.kotlinmania.rustlang.core.str.Chars

/**
 * An iterator that allows peeking at an element before deciding to accept it.
 *
 * See [`peekingTakeWhile`](Itertools.peekingTakeWhile)
 * for more information.
 *
 * This is implemented by peeking adaptors like peekable and put back,
 * but also by a few iterators that can be peeked natively, like the slice’s
 * by reference iterator ([std.slice.Iter]).
 */
public interface PeekingNext {
    /**
     * Pass a reference to the next iterator element to the closure `accept`;
     * if `accept` returns `true`, return it as the next element,
     * else `None`.
     */
    public fun peekingNext(accept: (Item) -> Boolean): Item?
}

public fun <Item, I> Peekable<I>.peekingNext(accept: (Item) -> Boolean): Item? where I : Iterator<Item> {
    when (val matchVal = this.peek()) {
        null -> {}
        else -> {
            val r = matchVal
            if (!accept(r)) {
                return null
            }
        }
    }
    return this.next()
}

public fun <Item, I> PutBack<I, Item>.peekingNext(accept: (Item) -> Boolean): Item? where I : Iterator<Item> {
    return when (val matchVal = this.next()) {
        null -> {
            null
        }
        else -> {
            val r = matchVal
            if (!accept(r)) {
                this.putBack(r)
                return null
            }
            r
        }
    }
}

public fun <T> RepeatN<T>.peekingNext(accept: (Item) -> Boolean): Item? {
    val r = (this.elt ?: return null)
    if (!accept(r)) {
        return null
    }
    return this.next()
}

/**
 * An iterator adaptor that takes items while a closure returns `true`.
 *
 * See [`peekingTakeWhile`](Itertools.peekingTakeWhile)
 * for more information.
 */
public open class PeekingTakeWhile<I, F, Item>(
    public var iter: I,
    public var f: F,
) where I : Iterator<Item> {
    // cloning a Rev has no extra overhead; peekable and put backs are never DEI.
    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "PeekingTakeWhile").field("iter", this.iter).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

/**
 * Create a `PeekingTakeWhile`
 */
public fun <Item, I, F> peekingTakeWhile(iter: I, f: F): PeekingTakeWhile<I, F, Item> where I : Iterator<Item> = PeekingTakeWhile(iter = iter, f = f)

public fun <I> (PeekingTakeWhile<I, (Item) -> Boolean, Item>).next(): Item? where I : PeekingNext = this.iter.peekingNext(this.f)

public fun <I> (PeekingTakeWhile<I, (Item) -> Boolean, Item>).sizeHint(): Pair<Int, Int?> where I : PeekingNext = Pair(0, this.iter.sizeHint().second)

public fun <I> (PeekingTakeWhile<I, (Item) -> Boolean, Item>).peekingNext(g: (Item) -> Boolean): Item? where I : PeekingNext {
    val f = this.f
    return this.iter.peekingNext({ r -> f(r) && g(r) })
}

public fun <T> ArrayDeque<T>.peekingNext(accept: (Item) -> Boolean): Item? {
    var selfMut = this
    val savedState = selfMut.clone()
    when (val matchVal = selfMut.next()) {
        null -> {}
        else -> {
            val r = matchVal
            if (!accept(r)) {
                selfMut = savedState
            } else {
                return r
            }
        }
    }
    return null
}

public fun Chars.peekingNext(accept: (Item) -> Boolean): Item? {
    var selfMut = this
    val savedState = selfMut.clone()
    when (val matchVal = selfMut.next()) {
        null -> {}
        else -> {
            val r = matchVal
            if (!accept(r)) {
                selfMut = savedState
            } else {
                return r
            }
        }
    }
    return null
}

public fun CharIndices.peekingNext(accept: (Item) -> Boolean): Item? {
    var selfMut = this
    val savedState = selfMut.clone()
    when (val matchVal = selfMut.next()) {
        null -> {}
        else -> {
            val r = matchVal
            if (!accept(r)) {
                selfMut = savedState
            } else {
                return r
            }
        }
    }
    return null
}

public fun Bytes.peekingNext(accept: (Item) -> Boolean): Item? {
    var selfMut = this
    val savedState = selfMut.clone()
    when (val matchVal = selfMut.next()) {
        null -> {}
        else -> {
            val r = matchVal
            if (!accept(r)) {
                selfMut = savedState
            } else {
                return r
            }
        }
    }
    return null
}

public fun <T> Iter<T>.peekingNext(accept: (Item) -> Boolean): Item? {
    var selfMut = this
    val savedState = selfMut.clone()
    when (val matchVal = selfMut.next()) {
        null -> {}
        else -> {
            val r = matchVal
            if (!accept(r)) {
                selfMut = savedState
            } else {
                return r
            }
        }
    }
    return null
}

public fun <T> Empty<T>.peekingNext(accept: (Item) -> Boolean): Item? {
    var selfMut = this
    val savedState = selfMut.clone()
    when (val matchVal = selfMut.next()) {
        null -> {}
        else -> {
            val r = matchVal
            if (!accept(r)) {
                selfMut = savedState
            } else {
                return r
            }
        }
    }
    return null
}

public fun <Item, I> Rev<I>.peekingNext(accept: (Item) -> Boolean): Item? where I : PeekingNext, I : Iterator<Item> {
    var selfMut = this
    val savedState = selfMut.clone()
    when (val matchVal = selfMut.next()) {
        null -> {}
        else -> {
            val r = matchVal
            if (!accept(r)) {
                selfMut = savedState
            } else {
                return r
            }
        }
    }
    return null
}
