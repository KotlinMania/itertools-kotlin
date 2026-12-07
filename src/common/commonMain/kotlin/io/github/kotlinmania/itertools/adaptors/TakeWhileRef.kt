package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.itertools.PeekingNext
import io.github.kotlinmania.itertools.PutBackN
import io.github.kotlinmania.itertools.SizeHint
import io.github.kotlinmania.itertools.addScalar

/**
 * An iterator adapter that yields elements while [predicate] returns true
 * without consuming the first element for which [predicate] returns false
 * when the underlying iterator supports put-back, peeking, or list rollback.
 */
class TakeWhileRef<T>(
    private val iter: Iterator<T>,
    private val predicate: (T) -> Boolean,
) : Iterator<T> {
    private val peeked: ArrayDeque<T> = ArrayDeque(1)
    private var done: Boolean = false

    private fun computeHasNext(): Boolean {
        if (done) return false
        if (peeked.isNotEmpty()) return true
        when (iter) {
            is PutBack<T> -> {
                if (!iter.hasNext()) {
                    done = true
                    return false
                }
                val nextVal = iter.next()
                if (predicate(nextVal)) {
                    peeked.addLast(nextVal)
                    return true
                }
                iter.putBack(nextVal)
                done = true
                return false
            }
            is io.github.kotlinmania.itertools.PutBack<T> -> {
                if (!iter.hasNext()) {
                    done = true
                    return false
                }
                val nextVal = iter.next()
                if (predicate(nextVal)) {
                    peeked.addLast(nextVal)
                    return true
                }
                iter.putBack(nextVal)
                done = true
                return false
            }
            is PutBackN<T> -> {
                if (!iter.hasNext()) {
                    done = true
                    return false
                }
                val nextVal = iter.next()
                if (predicate(nextVal)) {
                    peeked.addLast(nextVal)
                    return true
                }
                iter.putBack(nextVal)
                done = true
                return false
            }
            is ListIterator<T> -> {
                if (!iter.hasNext()) {
                    done = true
                    return false
                }
                val nextVal = iter.next()
                if (predicate(nextVal)) {
                    peeked.addLast(nextVal)
                    return true
                }
                iter.previous()
                done = true
                return false
            }
            is PeekingNext<T> -> {
                val accepted = iter.peekingNext(predicate)
                if (accepted != null) {
                    peeked.addLast(accepted)
                    return true
                }
                done = true
                return false
            }
            else -> {
                if (!iter.hasNext()) {
                    done = true
                    return false
                }
                val nextVal = iter.next()
                if (predicate(nextVal)) {
                    peeked.addLast(nextVal)
                    return true
                }
                done = true
                return false
            }
        }
    }

    override fun hasNext(): Boolean = computeHasNext()

    override fun next(): T {
        if (!hasNext()) {
            throw NoSuchElementException("TakeWhileRef exhausted")
        }
        return peeked.removeFirst()
    }

    /** Returns the size hint for this iterator. */
    fun sizeHint(): SizeHint {
        if (done) return SizeHint(0, 0)
        val x = if (peeked.isNotEmpty()) 1 else 0
        val (_, upper) = sizeHintOf(iter)
        return addScalar(SizeHint(0, upper), x).let { SizeHint(x, it.upper) }
    }
}

/**
 * Create a new [TakeWhileRef] iterator.
 */
fun <T> takeWhileRef(iterable: Iterable<T>, predicate: (T) -> Boolean): TakeWhileRef<T> =
    TakeWhileRef(iterable.iterator(), predicate)

/**
 * Create a new [TakeWhileRef] iterator from an [Iterator].
 */
fun <T> takeWhileRef(iter: Iterator<T>, predicate: (T) -> Boolean): TakeWhileRef<T> =
    TakeWhileRef(iter, predicate)
