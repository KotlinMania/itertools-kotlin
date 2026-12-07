// port-lint: source pad_tail.rs
package io.github.kotlinmania.itertools

import io.github.kotlinmania.itertools.adaptors.DoubleEndedSource
import kotlin.jvm.JvmName

/**
 * An iterator adaptor that pads a sequence to a minimum length by filling
 * missing elements using a function.
 *
 * Iterator element type is the source iterator's element type.
 *
 * See [padUsing] for more information.
 */
public class PadUsing<T>(
    iter: Iterator<T>,
    private var min: Int,
    private val sourceHint: SizeHint,
    private val filler: (Int) -> T,
) : Iterator<T> {
    private val source: DoubleEndedSource<T> = DoubleEndedSource(iter)
    private var pos: Int = 0
    private var backConsumed: Int = 0
    private var sourceExhausted: Boolean = false

    constructor(list: List<T>, min: Int, filler: (Int) -> T) : this(
        list.iterator(),
        min,
        SizeHint(list.size, list.size),
        filler,
    )

    override fun hasNext(): Boolean {
        if (!sourceExhausted && source.hasNext()) return true
        sourceExhausted = true
        return pos < min
    }

    override fun next(): T {
        if (!sourceExhausted) {
            if (source.hasNext()) {
                pos += 1
                return source.nextFront()
            }
            sourceExhausted = true
        }
        if (pos < min) {
            val produced = filler(pos)
            pos += 1
            return produced
        }
        throw NoSuchElementException("PadUsing exhausted")
    }

    /** Returns the next element from the back, sharing state with front iteration. */
    fun nextBack(): T? {
        val rem = if (sourceExhausted) 0 else source.remainingCountForBack()
        val sourceEnd = pos + rem
        return if (min > pos && min > sourceEnd) {
            min -= 1
            filler(min)
        } else if (rem > 0) {
            if (min == sourceEnd) {
                min -= 1
            }
            backConsumed += 1
            source.nextBack()
        } else {
            null
        }
    }

    /** Returns the size hint. */
    fun sizeHint(): SizeHint {
        val tail = if (pos < min) min - pos else 0
        val remaining = subScalar(sourceHint, pos + backConsumed)
        return max(remaining, SizeHint(tail, tail))
    }

    /** Consumes the adaptor with a left fold. */
    fun <B> fold(initial: B, operation: (B, T) -> B): B {
        var acc = initial
        while (hasNext()) {
            acc = operation(acc, next())
        }
        return acc
    }

    /** Consumes the adaptor with a right fold. */
    fun <B> rfold(initial: B, operation: (B, T) -> B): B {
        var acc = initial
        while (true) {
            val item = nextBack() ?: break
            acc = operation(acc, item)
        }
        return acc
    }
}

/**
 * Create a new [PadUsing] iterator.
 *
 * Drains [iter]; if fewer than [min] elements have been produced, calls
 * [filler] with each missing zero-based position until the minimum length is
 * reached. If the source produces at least [min] elements, [filler] is never
 * called.
 */
@JvmName("padUsingIter")
public fun <T> padUsing(iter: Iterator<T>, min: Int, filler: (Int) -> T): PadUsing<T> =
    PadUsing(iter, min, SizeHint(0, null), filler)

@JvmName("padUsingIterable")
public fun <T> padUsing(iterable: Iterable<T>, min: Int, filler: (Int) -> T): PadUsing<T> =
    if (iterable is List<T>) {
        PadUsing(iterable, min, filler)
    } else {
        PadUsing(iterable.iterator(), min, padTailIterableHint(iterable), filler)
    }

private fun padTailIterableHint(it: Iterable<*>): SizeHint =
    when (it) {
        is Collection<*> -> SizeHint(it.size, it.size)
        else -> SizeHint(0, null)
    }
