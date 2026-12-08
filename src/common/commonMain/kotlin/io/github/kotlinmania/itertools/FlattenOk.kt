// port-lint: source flatten_ok.rs
package io.github.kotlinmania.itertools

import io.github.kotlinmania.itertools.adaptors.DoubleEndedSource

/**
 * A Result type with custom success and error types.
 */
sealed class ItemResult<out T, out E> {
    /** Successful variant containing [value]. */
    data class Ok<out T>(
        val value: T,
    ) : ItemResult<T, Nothing>()

    /** Error variant containing [error]. */
    data class Err<out E>(
        val error: E,
    ) : ItemResult<Nothing, E>()

    /** Returns true if this is an [Ok] variant. */
    fun isOk(): Boolean = this is Ok

    /** Returns true if this is an [Err] variant. */
    fun isErr(): Boolean = this is Err

    /** Returns the value if [Ok], or null if [Err]. */
    fun getOrNull(): T? =
        when (this) {
            is Ok -> value
            is Err -> null
        }

    /** Returns the value if [Ok], or throws NoSuchElementException if [Err]. */
    fun unwrap(): T =
        when (this) {
            is Ok -> value
            is Err -> throw NoSuchElementException("Called unwrap on Err: $error")
        }

    /** Returns the error if [Err], or throws NoSuchElementException if [Ok]. */
    fun unwrapErr(): E =
        when (this) {
            is Ok -> throw NoSuchElementException("Called unwrapErr on Ok: $value")
            is Err -> error
        }
}

/**
 * An iterator adaptor that flattens `Ok` values and allows `Err` values through unchanged.
 *
 * See [flattenOk] for more information.
 */
class FlattenOk<T, E> internal constructor(
    iter: Iterator<ItemResult<Iterable<T>, E>>,
) : Iterator<ItemResult<T, E>> {
    private val outer: DoubleEndedSource<ItemResult<Iterable<T>, E>> = DoubleEndedSource(iter)
    private var innerFront: ArrayDeque<T>? = null
    private var innerBack: ArrayDeque<T>? = null
    private var peeked: ItemResult<T, E>? = null

    private fun advance() {
        if (peeked != null) return
        while (true) {
            val front = innerFront
            if (front != null && front.isNotEmpty()) {
                peeked = ItemResult.Ok(front.removeFirst())
                return
            }
            innerFront = null
            if (!outer.hasNext()) {
                val back = innerBack
                if (back != null && back.isNotEmpty()) {
                    peeked = ItemResult.Ok(back.removeFirst())
                    return
                }
                innerBack = null
                return
            }
            when (val item = outer.nextFront()) {
                is ItemResult.Ok -> {
                    val deque = ArrayDeque<T>()
                    for (v in item.value) deque.addLast(v)
                    if (deque.isNotEmpty()) {
                        innerFront = deque
                    }
                }
                is ItemResult.Err -> {
                    peeked = ItemResult.Err(item.error)
                    return
                }
            }
        }
    }

    override fun hasNext(): Boolean {
        advance()
        return peeked != null
    }

    override fun next(): ItemResult<T, E> {
        advance()
        val current =
            peeked
                ?: throw NoSuchElementException("FlattenOk exhausted")
        peeked = null
        return current
    }

    /**
     * Yields the next element from the back of the iterator.
     */
    fun nextBack(): ItemResult<T, E>? {
        while (true) {
            val back = innerBack
            if (back != null && back.isNotEmpty()) {
                return ItemResult.Ok(back.removeLast())
            }
            innerBack = null

            if (outer.hasBack()) {
                when (val item = outer.nextBack()) {
                    is ItemResult.Ok -> {
                        val deque = ArrayDeque<T>()
                        for (v in item.value) deque.addLast(v)
                        if (deque.isNotEmpty()) {
                            innerBack = deque
                            return ItemResult.Ok(deque.removeLast())
                        }
                    }
                    is ItemResult.Err -> {
                        return ItemResult.Err(item.error)
                    }
                }
            } else {
                val front = innerFront
                if (front != null && front.isNotEmpty()) {
                    return ItemResult.Ok(front.removeLast())
                }
                innerFront = null
                val buffered = peeked
                peeked = null
                return buffered
            }
        }
    }

    /**
     * Folds every element into an accumulator by applying an operation.
     */
    fun <B> fold(init: B, f: (B, ItemResult<T, E>) -> B): B {
        var acc = init
        val buffered = peeked
        if (buffered != null) {
            peeked = null
            acc = f(acc, buffered)
        }
        val front = innerFront
        if (front != null) {
            while (front.isNotEmpty()) {
                acc = f(acc, ItemResult.Ok(front.removeFirst()))
            }
            innerFront = null
        }
        while (outer.hasNext()) {
            when (val item = outer.nextFront()) {
                is ItemResult.Ok -> {
                    for (v in item.value) {
                        acc = f(acc, ItemResult.Ok(v))
                    }
                }
                is ItemResult.Err -> {
                    acc = f(acc, ItemResult.Err(item.error))
                }
            }
        }
        val back = innerBack
        if (back != null) {
            while (back.isNotEmpty()) {
                acc = f(acc, ItemResult.Ok(back.removeFirst()))
            }
            innerBack = null
        }
        return acc
    }

    /**
     * Folds every element from the back into an accumulator by applying an operation.
     */
    fun <B> rfold(init: B, f: (B, ItemResult<T, E>) -> B): B {
        var acc = init
        while (true) {
            val item = nextBack() ?: break
            acc = f(acc, item)
        }
        return acc
    }

    /**
     * Size hint for the iterator adaptor.
     */
    fun sizeHint(): SizeHint = SizeHint(0, null)
}

/**
 * Create a new [FlattenOk] iterator adaptor.
 */
fun <T, E> flattenOk(iter: Iterator<ItemResult<Iterable<T>, E>>): FlattenOk<T, E> =
    FlattenOk(iter)

/**
 * Create a new [FlattenOk] iterator adaptor from an [Iterable].
 */
fun <T, E> flattenOk(iterable: Iterable<ItemResult<Iterable<T>, E>>): FlattenOk<T, E> =
    FlattenOk(iterable.iterator())

/**
 * Collect items into a single [ItemResult.Ok] containing a list, or the first [ItemResult.Err].
 */
fun <T, E> Iterator<ItemResult<T, E>>.collectResult(): ItemResult<List<T>, E> {
    val list = mutableListOf<T>()
    while (hasNext()) {
        when (val item = next()) {
            is ItemResult.Ok -> list.add(item.value)
            is ItemResult.Err -> return ItemResult.Err(item.error)
        }
    }
    return ItemResult.Ok(list)
}
