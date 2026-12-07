package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.itertools.SizeHint

/**
 * An iterator adaptor that filters nullable iterator elements and produces non-null elements.
 * Stops on the first null encountered.
 */
class WhileSome<T : Any>(
    private val iter: Iterator<T?>,
) : Iterator<T> {
    private var nextItem: T? = null
    private var hasNextCalculated = false
    private var exhausted = false

    private fun computeHasNext(): Boolean {
        if (exhausted) return false
        if (!hasNextCalculated) {
            if (iter.hasNext()) {
                val item = iter.next()
                if (item != null) {
                    nextItem = item
                    hasNextCalculated = true
                } else {
                    exhausted = true
                    return false
                }
            } else {
                exhausted = true
                return false
            }
        }
        return true
    }

    override fun hasNext(): Boolean = computeHasNext()

    override fun next(): T {
        if (!hasNext()) {
            throw NoSuchElementException("WhileSome iterator exhausted")
        }
        val item = nextItem ?: throw NoSuchElementException("WhileSome iterator exhausted")
        nextItem = null
        hasNextCalculated = false
        return item
    }

    /** Returns the size hint for this iterator. */
    fun sizeHint(): SizeHint {
        if (hasNextCalculated) {
            val (_, upper) = sizeHintOf(iter)
            val combinedUpper = upper?.let { if (it == Int.MAX_VALUE) null else it + 1 }
            return SizeHint(1, combinedUpper)
        }
        if (exhausted) return SizeHint(0, 0)
        val (_, upper) = sizeHintOf(iter)
        return SizeHint(0, upper)
    }

    /** Fold over elements. */
    fun <B> fold(init: B, f: (B, T) -> B): B {
        var acc = init
        while (hasNext()) {
            acc = f(acc, next())
        }
        return acc
    }
}

/**
 * Create a new [WhileSome] iterator.
 */
fun <T : Any> whileSome(iter: Iterator<T?>): WhileSome<T> = WhileSome(iter)

/**
 * Create a new [WhileSome] iterator from an [Iterable].
 */
fun <T : Any> whileSome(iterable: Iterable<T?>): WhileSome<T> = WhileSome(iterable.iterator())
