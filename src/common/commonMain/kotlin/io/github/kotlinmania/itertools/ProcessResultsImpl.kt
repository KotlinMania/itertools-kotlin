// port-lint: source process_results_impl.rs
package io.github.kotlinmania.itertools

import io.github.kotlinmania.itertools.adaptors.DoubleEndedSource

internal class ErrorHolder<E> {
    var hasError: Boolean = false
    var error: E? = null
}

/**
 * An iterator that produces only the `T` values as long as the
 * inner iterator produces `ItemResult.Ok(T)`.
 *
 * Used by [processResults].
 */
class ProcessResults<T, E> internal constructor(
    iter: Iterator<ItemResult<T, E>>,
    private val errorHolder: ErrorHolder<E>,
) : Iterator<T> {
    private val source: DoubleEndedSource<ItemResult<T, E>> = DoubleEndedSource(iter)
    private val nextQueue: ArrayDeque<T> = ArrayDeque(1)

    private fun advance() {
        if (nextQueue.isNotEmpty() || errorHolder.hasError) return
        if (!source.hasNext()) return
        when (val item = source.nextFront()) {
            is ItemResult.Ok -> nextQueue.addLast(item.value)
            is ItemResult.Err -> {
                errorHolder.hasError = true
                errorHolder.error = item.error
            }
        }
    }

    override fun hasNext(): Boolean {
        advance()
        return nextQueue.isNotEmpty()
    }

    override fun next(): T {
        advance()
        if (nextQueue.isEmpty()) {
            throw NoSuchElementException("ProcessResults exhausted")
        }
        return nextQueue.removeFirst()
    }

    /** Returns the size hint for this iterator. */
    fun sizeHint(): SizeHint = SizeHint(0, null)

    /** Consumes the iterator and folds elements with [init] and [f]. */
    fun <B> fold(init: B, f: (B, T) -> B): B {
        var acc = init
        while (hasNext()) {
            acc = f(acc, next())
        }
        return acc
    }

    /** Returns the next element from the back, stopping on `Err`, or null when exhausted. */
    fun nextBack(): T? {
        if (errorHolder.hasError) return null
        if (source.hasBack()) {
            return when (val item = source.nextBack()) {
                is ItemResult.Ok -> item.value
                is ItemResult.Err -> {
                    errorHolder.hasError = true
                    errorHolder.error = item.error
                    null
                }
            }
        }
        return if (nextQueue.isNotEmpty()) nextQueue.removeLast() else null
    }

    /** Folds elements in reverse order. */
    fun <B> rfold(init: B, f: (B, T) -> B): B {
        var acc = init
        while (!errorHolder.hasError && (source.hasBack() || nextQueue.isNotEmpty())) {
            val item =
                if (source.hasBack()) {
                    when (val res = source.nextBack()) {
                        is ItemResult.Ok -> res.value
                        is ItemResult.Err -> {
                            errorHolder.hasError = true
                            errorHolder.error = res.error
                            break
                        }
                    }
                } else {
                    nextQueue.removeLast()
                }
            acc = f(acc, item)
        }
        return acc
    }
}

/**
 * “Lift” a function of the values of an iterator so that it can process
 * an iterator of [ItemResult] values instead.
 */
@Suppress("UNCHECKED_CAST")
fun <T, E, R> processResults(
    iterable: Iterable<ItemResult<T, E>>,
    processor: (Iterator<T>) -> R,
): ItemResult<R, E> {
    val errorHolder = ErrorHolder<E>()
    val pr = ProcessResults(iterable.iterator(), errorHolder)
    val result = processor(pr)
    return if (errorHolder.hasError) {
        ItemResult.Err(errorHolder.error as E)
    } else {
        ItemResult.Ok(result)
    }
}

/**
 * “Lift” a function of the values of an iterator so that it can process
 * an iterator of [ItemResult] values instead.
 */
@Suppress("UNCHECKED_CAST")
fun <T, E, R> processResults(
    iterator: Iterator<ItemResult<T, E>>,
    processor: (Iterator<T>) -> R,
): ItemResult<R, E> {
    val errorHolder = ErrorHolder<E>()
    val pr = ProcessResults(iterator, errorHolder)
    val result = processor(pr)
    return if (errorHolder.hasError) {
        ItemResult.Err(errorHolder.error as E)
    } else {
        ItemResult.Ok(result)
    }
}
