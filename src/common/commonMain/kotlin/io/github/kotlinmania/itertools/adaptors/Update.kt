package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.itertools.SizeHint

/**
 * An iterator adapter to apply a mutating function to each element before yielding it.
 */
class Update<T>(
    private val iter: Iterator<T>,
    private val action: (T) -> Unit,
) : Iterator<T> {
    private val source: DoubleEndedSource<T> = DoubleEndedSource(iter)

    override fun hasNext(): Boolean = source.hasNext()

    override fun next(): T {
        if (!source.hasNext()) {
            throw NoSuchElementException("Update exhausted")
        }
        val item = source.nextFront()
        action(item)
        return item
    }

    /** Returns the size hint for this iterator. */
    fun sizeHint(): SizeHint = sizeHintOf(iter)

    /** Fold over elements. */
    fun <Acc> fold(init: Acc, g: (Acc, T) -> Acc): Acc {
        var acc = init
        while (hasNext()) {
            acc = g(acc, next())
        }
        return acc
    }

    /** Collect remaining elements. */
    fun collect(): List<T> {
        val result = mutableListOf<T>()
        while (hasNext()) {
            result.add(next())
        }
        return result
    }

    /** Yield the previous element from the back after applying [action], or null when exhausted. */
    fun nextBack(): T? {
        if (!source.hasBack()) return null
        val item = source.nextBack()
        action(item)
        return item
    }
}

/**
 * Create a new [Update] iterator.
 */
fun <T> update(iter: Iterator<T>, action: (T) -> Unit): Update<T> =
    Update(iter, action)

/**
 * Create a new [Update] iterator from an [Iterable].
 */
fun <T> update(iterable: Iterable<T>, action: (T) -> Unit): Update<T> =
    Update(iterable.iterator(), action)
